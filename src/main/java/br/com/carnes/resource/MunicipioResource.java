package br.com.carnes.resource;

import br.com.carnes.Carne;
import br.com.carnes.Endereco;
import br.com.carnes.Estado;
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
import java.util.List;
import jakarta.annotation.security.RolesAllowed;

@Path("/municipios")
@RolesAllowed("admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MunicipioResource {

    @GET
    public List<Municipio> listar() {
        return Municipio.listAll();
    }

    @POST
    @Transactional
    public Municipio cadastrar(Municipio municipio) {
        if (municipio == null) {
            throw new BadRequestException("Município é obrigatório");
        }
        municipio.estado = resolverEstado(municipio.estado);
        municipio.persist();
        return municipio;
    }

    @GET
    @Path("/{id}")
    public Municipio buscarPorId(@PathParam("id") Long id) {
        Municipio municipio = Municipio.findById(id);
        if (municipio == null) {
            throw new NotFoundException("Município não encontrado");
        }
        return municipio;
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Municipio atualizar(@PathParam("id") Long id, Municipio dados) {
        if (dados == null) {
            throw new BadRequestException("Município é obrigatório");
        }
        Municipio municipio = Municipio.findById(id);
        if (municipio == null) {
            throw new NotFoundException("Município não encontrado");
        }
        municipio.nome = dados.nome;
        municipio.estado = resolverEstado(dados.estado);
        return municipio;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(@PathParam("id") Long id) {
        Municipio municipio = Municipio.findById(id);
        if (municipio == null) {
            throw new NotFoundException("Município não encontrado");
        }
        if (Carne.count("municipio", municipio) > 0 || Endereco.count("municipioReferencia", municipio) > 0) {
            throw new WebApplicationException("Município possui registros associados", Response.Status.CONFLICT);
        }
        municipio.delete();
    }

    private Estado resolverEstado(Estado informado) {
        if (informado == null) {
            throw new BadRequestException("Estado é obrigatório");
        }
        if (informado.id == null) {
            throw new BadRequestException("Estado deve ser informado por ID");
        }
        Estado estado = Estado.findById(informado.id);
        if (estado == null) {
            throw new NotFoundException("Estado não encontrado");
        }
        return estado;
    }
}