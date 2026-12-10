package br.com.carnes.resource;

import br.com.carnes.Categoria;
import br.com.carnes.Carne;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import jakarta.ws.rs.core.Response;
import jakarta.annotation.security.RolesAllowed;

@Path("/categorias")
@RolesAllowed("admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CategoriaResource {

    @GET
    public List<Categoria> listar() {
        return Categoria.listAll();
    }

    @POST
    @Transactional
    public Categoria cadastrar(Categoria categoria) {
        if (categoria == null) {
            throw new BadRequestException("Categoria é obrigatória");
        }
        categoria.persist();
        return categoria;
    }

    @GET
    @Path("/{id}")
    public Categoria buscarPorId(@PathParam("id") Long id) {
        Categoria categoria = Categoria.findById(id);

        if (categoria == null) {
            throw new NotFoundException("Categoria não encontrada");
        }

        return categoria;
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Categoria atualizar(
            @PathParam("id") Long id, Categoria dados) {
        if (dados == null) {
            throw new BadRequestException("Categoria é obrigatória");
        }

        Categoria categoria = Categoria.findById(id);

        if (categoria == null) {
            throw new NotFoundException("Categoria não encontrada");
        }

        categoria.nome = dados.nome;
        categoria.descricao = dados.descricao;

        return categoria;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(@PathParam("id") Long id) {
        Categoria categoria = Categoria.findById(id);
        if (categoria == null) {
            throw new NotFoundException("Categoria não encontrada");
        }
        if (Carne.find("select carne from Carne carne join carne.categorias categoria where categoria = ?1", categoria).count() > 0) {
            throw new WebApplicationException("Categoria está associada a carnes", Response.Status.CONFLICT);
        }
        categoria.delete();
    }
}