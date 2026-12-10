package br.com.carnes.resource;

import java.util.List;
import java.util.Locale;

import br.com.carnes.Endereco;
import br.com.carnes.Municipio;
import br.com.carnes.Usuario;
import br.com.carnes.dto.AlterarSenhaRequest;
import br.com.carnes.dto.AtualizarPerfilRequest;
import br.com.carnes.dto.EnderecoRequest;
import br.com.carnes.dto.EnderecoResponse;
import br.com.carnes.dto.PerfilResponse;
import br.com.carnes.service.DtoMapper;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

@Path("/me")
@RolesAllowed("cliente")
@Produces(MediaType.APPLICATION_JSON)
public class ClienteResource {

    private static final String EMAIL_PATTERN = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";

    @Inject
    JsonWebToken jwt;

    @Inject
    DtoMapper mapper;

    @GET
    @Transactional
    public PerfilResponse obterPerfil() {
        return mapper.perfil(usuarioAtual());
    }

    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    @Transactional
    public PerfilResponse atualizarPerfil(AtualizarPerfilRequest request) {
        if (request == null || request.nome() == null || request.nome().isBlank()
                || request.email() == null || !request.email().matches(EMAIL_PATTERN)
                || request.nome().trim().length() > 120 || request.email().length() > 254) {
            throw new BadRequestException("Nome e e-mail válidos são obrigatórios");
        }
        Usuario usuario = usuarioAtual();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (Usuario.find("email = ?1 and id <> ?2", email, usuario.id).firstResult() != null) {
            throw new jakarta.ws.rs.WebApplicationException(
                    "Já existe uma conta com este e-mail", Response.Status.CONFLICT);
        }
        usuario.nome = request.nome().trim();
        usuario.email = email;
        usuario.telefone = request.telefone() == null || request.telefone().isBlank()
                ? null : request.telefone().trim();
        return mapper.perfil(usuario);
    }

    @PUT
    @Path("/senha")
    @Consumes(MediaType.APPLICATION_JSON)
    @Transactional
    public Response alterarSenha(AlterarSenhaRequest request) {
        if (request == null || request.senhaAtual() == null || request.novaSenha() == null
                || request.novaSenha().length() < 8 || request.novaSenha().length() > 72) {
            throw new BadRequestException("Informe a senha atual e uma nova senha de 8 a 72 caracteres");
        }
        Usuario usuario = usuarioAtual();
        if (!BcryptUtil.matches(request.senhaAtual(), usuario.senhaHash)) {
            throw new BadRequestException("Senha atual inválida");
        }
        usuario.senhaHash = BcryptUtil.bcryptHash(request.novaSenha());
        return Response.noContent().build();
    }

    @GET
    @Path("/enderecos")
    @Transactional
    public List<EnderecoResponse> listarEnderecos() {
        return Endereco.<Endereco>list("cliente.id = ?1 order by id", usuarioAtual().id)
                .stream().map(mapper::endereco).toList();
    }

    @POST
    @Path("/enderecos")
    @Consumes(MediaType.APPLICATION_JSON)
    @Transactional
    public Response adicionarEndereco(EnderecoRequest request) {
        if (request == null) {
            throw new BadRequestException("Endereço é obrigatório");
        }
        Endereco endereco = criarEndereco(request, usuarioAtual());
        return Response.status(Response.Status.CREATED).entity(mapper.endereco(endereco)).build();
    }

    @DELETE
    @Path("/enderecos/{id}")
    @Transactional
    public Response excluirEndereco(@PathParam("id") Long id) {
        Endereco endereco = Endereco.find("id = ?1 and cliente.id = ?2", id, usuarioAtual().id).firstResult();
        if (endereco == null) {
            throw new NotFoundException("Endereço não encontrado");
        }
        if (endereco.fornecedor != null) {
            throw new jakarta.ws.rs.WebApplicationException("Endereço associado a fornecedor", Response.Status.CONFLICT);
        }
        endereco.delete();
        return Response.noContent().build();
    }

    private Usuario usuarioAtual() {
        Usuario usuario;
        try {
            usuario = Usuario.findById(Long.valueOf(jwt.getSubject()));
        } catch (NumberFormatException | NullPointerException e) {
            throw new NotFoundException("Conta do cliente não encontrada");
        }
        if (usuario == null || !"cliente".equals(usuario.perfil)) {
            throw new NotFoundException("Conta do cliente não encontrada");
        }
        return usuario;
    }

    private Endereco criarEndereco(EnderecoRequest request, Usuario usuario) {
        Municipio municipio = request.municipioId() == null ? null : Municipio.findById(request.municipioId());
        if (municipio == null) {
            throw new BadRequestException("Município válido é obrigatório");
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

    private String textoObrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new BadRequestException(campo + " é obrigatório");
        }
        return valor.trim();
    }
}
