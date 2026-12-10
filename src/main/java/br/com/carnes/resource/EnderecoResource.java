package br.com.carnes.resource;

import br.com.carnes.Endereco;
import br.com.carnes.Fornecedor;
import br.com.carnes.Municipio;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.annotation.security.RolesAllowed;
import java.util.List;

@Path("/enderecos")
@RolesAllowed("admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EnderecoResource {

    @GET
    public List<Endereco> listar() {
        return Endereco.listAll();
    }

    @POST
    @Transactional
    public Endereco cadastrar(Endereco endereco) {
        if (endereco == null) {
            throw new BadRequestException("Endereço é obrigatório");
        }
        endereco.municipioReferencia = resolverMunicipio(endereco.municipioReferencia);
        endereco.persist();
        return endereco;
    }

    @GET
    @Path("/{id}")
    public Endereco buscarPorId(@PathParam("id") Long id) {
        Endereco endereco = Endereco.findById(id);
        if (endereco == null) {
            throw new NotFoundException("Endereço não encontrado");
        }
        return endereco;
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Endereco atualizar(@PathParam("id") Long id, Endereco dados) {
        if (dados == null) {
            throw new BadRequestException("Endereço é obrigatório");
        }
        Endereco endereco = Endereco.findById(id);
        if (endereco == null) {
            throw new NotFoundException("Endereço não encontrado");
        }
        endereco.logradouro = dados.logradouro;
        endereco.numero = dados.numero;
        endereco.bairro = dados.bairro;
        endereco.cep = dados.cep;
        endereco.complemento = dados.complemento;
        endereco.municipio = dados.municipio;
        endereco.estado = dados.estado;
        endereco.municipioReferencia = resolverMunicipio(dados.municipioReferencia);
        return endereco;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(@PathParam("id") Long id) {
        Endereco endereco = Endereco.findById(id);
        if (endereco == null) {
            throw new NotFoundException("Endereço não encontrado");
        }
        if (Fornecedor.count("endereco", endereco) > 0 || endereco.cliente != null) {
            throw new WebApplicationException("Endereço está associado a um fornecedor ou cliente", Response.Status.CONFLICT);
        }
        endereco.delete();
    }

    private Municipio resolverMunicipio(Municipio informado) {
        if (informado == null) {
            throw new BadRequestException("Município é obrigatório");
        }
        if (informado.id == null) {
            throw new BadRequestException("Município deve ser informado por ID");
        }
        Municipio municipio = Municipio.findById(informado.id);
        if (municipio == null) {
            throw new NotFoundException("Município não encontrado");
        }
        return municipio;
    }
}