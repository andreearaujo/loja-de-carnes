package br.com.carnes.resource;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Locale;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import br.com.carnes.Endereco;
import br.com.carnes.Municipio;
import br.com.carnes.TokenRecuperacaoSenha;
import br.com.carnes.Usuario;
import br.com.carnes.dto.CadastroClienteRequest;
import br.com.carnes.dto.EnderecoRequest;
import br.com.carnes.dto.LoginRequest;
import br.com.carnes.dto.RecuperarSenhaRequest;
import br.com.carnes.dto.RedefinirSenhaRequest;
import br.com.carnes.dto.TokenResponse;
import br.com.carnes.service.JwtTokenService;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;

@Path("/auth")
@PermitAll
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    private static final Logger LOG = Logger.getLogger(AuthResource.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String EMAIL_PATTERN = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";

    @Inject
    JwtTokenService tokenService;

    @Inject
    Mailer mailer;

    @ConfigProperty(name = "ecommerce.password-reset.expiration-minutes", defaultValue = "30")
    long resetExpirationMinutes;

    @ConfigProperty(name = "ecommerce.password-reset.url", defaultValue = "http://localhost:3000/redefinir-senha")
    String resetUrl;

    @POST
    @Path("/registrar")
    @Transactional
    public Response registrar(CadastroClienteRequest request) {
        return criarCliente(request, false);
    }

    @POST
    @Path("/registrar/completo")
    @Transactional
    public Response registrarCompleto(CadastroClienteRequest request) {
        return criarCliente(request, true);
    }

    @POST
    @Path("/login")
    public TokenResponse login(LoginRequest request) {
        if (request == null || request.email() == null || request.senha() == null) {
            throw new BadRequestException("E-mail e senha são obrigatórios");
        }

        Usuario usuario = Usuario.find("email", normalizarEmail(request.email())).firstResult();

        if (usuario == null || !BcryptUtil.matches(request.senha(), usuario.senhaHash)) {
            LOG.warn("Tentativa de autenticacao invalida.");
            throw new NotAuthorizedException("Credenciais inválidas");
        }

        LOG.infof("Autenticacao realizada com sucesso (perfil=%s).", usuario.perfil);
        return tokenService.emitir(usuario);
    }

    @POST
    @Path("/esqueci-senha")
    @Transactional
    public Response solicitarRedefinicao(RecuperarSenhaRequest request) {
        if (request == null || request.email() == null || !request.email().matches(EMAIL_PATTERN)) {
            throw new BadRequestException("Informe um e-mail válido");
        }

        Usuario usuario = Usuario.find("email", normalizarEmail(request.email())).firstResult();

        if (usuario != null) {
            String token = gerarToken();

            TokenRecuperacaoSenha.delete("usuario", usuario);

            TokenRecuperacaoSenha redefinicao = new TokenRecuperacaoSenha();
            redefinicao.usuario = usuario;
            redefinicao.tokenHash = hash(token);
            redefinicao.expiraEm = OffsetDateTime.now().plusMinutes(resetExpirationMinutes);
            redefinicao.persist();

            String link = resetUrl + (resetUrl.contains("?") ? "&" : "?") + "token=" + token;

            if (io.quarkus.runtime.LaunchMode.current()
                    == io.quarkus.runtime.LaunchMode.DEVELOPMENT) {
                LOG.infof("LINK DE RECUPERACAO (somente desenvolvimento): %s", link);
            }

            mailer.send(Mail.withText(
                    usuario.email,
                    "Redefinição de senha",
                    "Use este link para redefinir sua senha. Ele expira em "
                            + resetExpirationMinutes + " minutos:\n" + link
            ));
        }

        return Response.accepted().entity(java.util.Map.of(
                "mensagem",
                "Se o e-mail estiver cadastrado, enviaremos as instruções de recuperação."
        )).build();
    }

    @POST
    @Path("/redefinir-senha")
    @Transactional
    public Response redefinirSenha(RedefinirSenhaRequest request) {
        if (request == null || request.token() == null || request.token().isBlank()) {
            throw new BadRequestException("Token é obrigatório");
        }

        validarSenha(request.novaSenha());

        TokenRecuperacaoSenha token = TokenRecuperacaoSenha.find(
                "tokenHash", hash(request.token())
        ).firstResult();

        if (token == null || !token.expiraEm.isAfter(OffsetDateTime.now())) {
            throw new NotFoundException("Token inválido ou expirado");
        }

        token.usuario.senhaHash = BcryptUtil.bcryptHash(request.novaSenha());
        token.delete();
        TokenRecuperacaoSenha.delete("usuario", token.usuario);

        return Response.noContent().build();
    }

    private Response criarCliente(CadastroClienteRequest request, boolean enderecoObrigatorio) {
        if (request == null) {
            throw new BadRequestException("Dados do cliente são obrigatórios");
        }

        validarNome(request.nome());
        validarEmail(request.email());
        validarSenha(request.senha());

        String email = normalizarEmail(request.email());

        if (Usuario.count("email", email) > 0) {
            throw new WebApplicationException(
                    "Já existe uma conta com este e-mail",
                    Response.Status.CONFLICT
            );
        }

        if (enderecoObrigatorio && request.endereco() == null) {
            throw new BadRequestException("Endereço é obrigatório no cadastro completo");
        }

        Usuario usuario = new Usuario();
        usuario.nome = request.nome().trim();
        usuario.email = email;
        usuario.telefone = request.telefone() == null ? null : request.telefone().trim();
        usuario.perfil = "cliente";
        usuario.senhaHash = BcryptUtil.bcryptHash(request.senha());
        usuario.persist();

        if (request.endereco() != null) {
            usuario.enderecos.add(criarEndereco(request.endereco(), usuario));
        }

        return Response.status(Response.Status.CREATED)
                .entity(tokenService.emitir(usuario))
                .build();
    }

    private Endereco criarEndereco(EnderecoRequest request, Usuario usuario) {
        if (request.municipioId() == null) {
            throw new BadRequestException("Município é obrigatório no endereço");
        }

        Municipio municipio = Municipio.findById(request.municipioId());

        if (municipio == null) {
            throw new NotFoundException("Município não encontrado");
        }

        Endereco endereco = new Endereco();
        endereco.logradouro = textoObrigatorio(request.logradouro(), "Logradouro");
        endereco.numero = textoObrigatorio(request.numero(), "Número");
        endereco.bairro = textoObrigatorio(request.bairro(), "Bairro");
        endereco.cep = textoObrigatorio(request.cep(), "CEP");
        endereco.complemento = request.complemento();
        endereco.municipioReferencia = municipio;
        endereco.cliente = usuario;
        endereco.persist();

        return endereco;
    }

    private String gerarToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String hash(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(valor.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 não está disponível", e);
        }
    }

    private void validarNome(String nome) {
        textoObrigatorio(nome, "Nome");

        if (nome.trim().length() > 120) {
            throw new BadRequestException("Nome deve ter no máximo 120 caracteres");
        }
    }

    private void validarEmail(String email) {
        if (email == null || !email.matches(EMAIL_PATTERN) || email.length() > 254) {
            throw new BadRequestException("Informe um e-mail válido");
        }
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validarSenha(String senha) {
        if (senha == null || senha.length() < 8 || senha.length() > 72) {
            throw new BadRequestException("A senha deve ter entre 8 e 72 caracteres");
        }
    }

    private String textoObrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new BadRequestException(campo + " é obrigatório");
        }

        return valor.trim();
    }
}