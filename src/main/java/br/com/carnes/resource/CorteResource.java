package br.com.carnes.resource;

import br.com.carnes.Corte;
import br.com.carnes.Carne;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import jakarta.ws.rs.core.Response;
import jakarta.annotation.security.RolesAllowed;

@Path("/cortes")
@RolesAllowed("admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CorteResource {

    @GET
    public List<Corte> listar() {
        return Corte.listAll();
    }

    @POST
    @Transactional
    public Corte cadastrar(Corte corte) {
        if (corte == null) {
            throw new BadRequestException("Corte é obrigatório");
        }
        corte.persist();
        return corte;
    }

    @GET
    @Path("/{id}")
    public Corte buscarPorId(@PathParam("id") Long id) {
        Corte corte = Corte.findById(id);

        if (corte == null) {
            throw new NotFoundException("Corte não encontrado");
        }

        return corte;
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Corte atualizar(@PathParam("id") Long id, Corte dados) {
        if (dados == null) {
            throw new BadRequestException("Corte é obrigatório");
        }
        Corte corte = Corte.findById(id);

        if (corte == null) {
            throw new NotFoundException("Corte não encontrado");
        }

        corte.nome = dados.nome;

        return corte;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(@PathParam("id") Long id) {
        Corte corte = Corte.findById(id);
        if (corte == null) {
            throw new NotFoundException("Corte não encontrado");
        }
        if (Carne.count("corte", corte) > 0) {
            throw new WebApplicationException("Corte está associado a carnes", Response.Status.CONFLICT);
        }
        corte.delete();
    }
}