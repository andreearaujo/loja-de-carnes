package br.com.carnes.resource;

import br.com.carnes.Marca;
import br.com.carnes.Carne;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import jakarta.ws.rs.core.Response;
import jakarta.annotation.security.RolesAllowed;

@Path("/marcas")
@RolesAllowed("admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MarcaResource {

    @GET
    public List<Marca> listar() {
        return Marca.listAll();
    }

    @POST
    @Transactional
    public Marca cadastrar(Marca marca) {
        if (marca == null) {
            throw new BadRequestException("Marca é obrigatória");
        }
        marca.persist();
        return marca;
    }

    @GET
    @Path("/{id}")
    public Marca buscarPorId(@PathParam("id") Long id) {
        Marca marca = Marca.findById(id);

        if (marca == null) {
            throw new NotFoundException("Marca não encontrada");
        }

        return marca;
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Marca atualizar(@PathParam("id") Long id, Marca dados) {
        if (dados == null) {
            throw new BadRequestException("Marca é obrigatória");
        }
        Marca marca = Marca.findById(id);

        if (marca == null) {
            throw new NotFoundException("Marca não encontrada");
        }

        marca.nome = dados.nome;
        marca.descricao = dados.descricao;

        return marca;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(@PathParam("id") Long id) {
        Marca marca = Marca.findById(id);
        if (marca == null) {
            throw new NotFoundException("Marca não encontrada");
        }
        if (Carne.count("marca", marca) > 0) {
            throw new WebApplicationException("Marca está associada a carnes", Response.Status.CONFLICT);
        }
        marca.delete();
    }
}