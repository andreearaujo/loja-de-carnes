package br.com.carnes.resource;

import br.com.carnes.Carne;
import br.com.carnes.Categoria;
import br.com.carnes.Corte;
import br.com.carnes.Lote;
import br.com.carnes.Marca;
import br.com.carnes.Municipio;
import br.com.carnes.ItemPedido;
import br.com.carnes.Usuario;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.transaction.Transactional;
import jakarta.annotation.security.RolesAllowed;
import java.util.List;
import java.util.ArrayList;

@Path("/carnes")
@RolesAllowed("admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CarneResource {

    @GET
    public List<Carne> listar() {
        return Carne.listAll();
    }

    @POST
    @Transactional
    public Carne cadastrar(Carne carne) {
        if (carne == null) {
            throw new BadRequestException("Carne é obrigatória");
        }
        carne.marca = resolverMarca(carne.marca);
        carne.corte = resolverCorte(carne.corte);
        carne.municipio = resolverMunicipio(carne.municipio);
        carne.persist();
        return carne;
    }

    @GET
    @Path("/{id}")
    public Carne buscarPorId(@PathParam("id") Long id) {
        Carne carne = Carne.findById(id);

        if (carne == null) {
            throw new NotFoundException("Carne não encontrada");
        }

        return carne;
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Carne atualizar(@PathParam("id") Long id, Carne dados) {
        if (dados == null) {
            throw new BadRequestException("Carne é obrigatória");
        }
        Carne carne = Carne.findById(id);

        if (carne == null) {
            throw new NotFoundException("Carne não encontrada");
        }

        carne.nome = dados.nome;
        carne.descricao = dados.descricao;
        carne.preco = dados.preco;
        carne.unidade = dados.unidade;
        carne.status = dados.status;
        carne.peso = dados.peso;
        carne.marca = resolverMarca(dados.marca);
        carne.corte = resolverCorte(dados.corte);
        carne.municipio = resolverMunicipio(dados.municipio);

        return carne;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(@PathParam("id") Long id) {
        Carne carne = Carne.findById(id);
        if (carne == null) {
            throw new NotFoundException("Carne não encontrada");
        }
        boolean emPedido = ItemPedido.count("carne", carne) > 0;
        boolean emFavoritos = Usuario.find(
                "select usuario from Usuario usuario join usuario.desejos carne where carne = ?1", carne)
                .count() > 0;
        if (!carne.categorias.isEmpty() || !carne.fornecedores.isEmpty()
                || Lote.count("carne", carne) > 0 || emPedido || emFavoritos) {
            throw new WebApplicationException(
                    "Carne possui categorias, fornecedores, lotes, pedidos ou favoritos associados",
                    Response.Status.CONFLICT);
        }
        carne.delete();
    }

    @GET
    @Path("/{id}/categorias")
    @Transactional
    public List<Categoria> listarCategorias(@PathParam("id") Long id) {
        Carne carne = buscarPorId(id);
        return new ArrayList<>(carne.categorias);
    }

    @PUT
    @Path("/{id}/categorias")
    @Transactional
    public List<Categoria> definirCategorias(@PathParam("id") Long id, List<Long> ids) {
        if (ids == null) {
            throw new BadRequestException("A lista de categorias é obrigatória");
        }
        Carne carne = buscarPorId(id);
        List<Categoria> categorias = new ArrayList<>();
        for (Long categoriaId : ids) {
            if (categoriaId == null) {
                throw new BadRequestException("IDs de categoria não podem ser nulos");
            }
            Categoria categoria = Categoria.findById(categoriaId);
            if (categoria == null) {
                throw new NotFoundException("Categoria " + categoriaId + " não encontrada");
            }
            if (!categorias.contains(categoria)) {
                categorias.add(categoria);
            }
        }
        carne.categorias.clear();
        carne.categorias.addAll(categorias);
        return new ArrayList<>(carne.categorias);
    }

    @GET
    @Path("/teste")
    @Produces(MediaType.TEXT_PLAIN)
    public String teste() {
        return "API funcionando";
    }

    private Marca resolverMarca(Marca informada) {
        if (informada == null) {
            return null;
        }
        if (informada.id == null) {
            throw new BadRequestException("Marca deve ser informada por ID");
        }
        Marca marca = Marca.findById(informada.id);
        if (marca == null) {
            throw new NotFoundException("Marca não encontrada");
        }
        return marca;
    }

    private Corte resolverCorte(Corte informado) {
        if (informado == null) {
            return null;
        }
        if (informado.id == null) {
            throw new BadRequestException("Corte deve ser informado por ID");
        }
        Corte corte = Corte.findById(informado.id);
        if (corte == null) {
            throw new NotFoundException("Corte não encontrado");
        }
        return corte;
    }

    private Municipio resolverMunicipio(Municipio informado) {
        if (informado == null) {
            return null;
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