package br.com.carnes.resource;

import br.com.carnes.Fornecedor;
import br.com.carnes.Carne;
import br.com.carnes.Endereco;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import java.util.ArrayList;
import jakarta.ws.rs.core.Response;
import jakarta.annotation.security.RolesAllowed;

@Path("/fornecedores")
@RolesAllowed("admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class FornecedorResource {

    @GET
    public List<Fornecedor> listar() {
        return Fornecedor.listAll();
    }

    @POST
    @Transactional
    public Fornecedor cadastrar(Fornecedor fornecedor) {
        if (fornecedor == null) {
            throw new BadRequestException("Fornecedor é obrigatório");
        }
        fornecedor.endereco = resolverEndereco(fornecedor.endereco, null);
        fornecedor.persist();
        return fornecedor;
    }

    @GET
    @Path("/{id}")
    public Fornecedor buscarPorId(@PathParam("id") Long id) {
        Fornecedor fornecedor = Fornecedor.findById(id);

        if (fornecedor == null) {
            throw new NotFoundException("Fornecedor não encontrado");
        }

        return fornecedor;
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Fornecedor atualizar(
            @PathParam("id") Long id, Fornecedor dados) {
        if (dados == null) {
            throw new BadRequestException("Fornecedor é obrigatório");
        }

        Fornecedor fornecedor = Fornecedor.findById(id);

        if (fornecedor == null) {
            throw new NotFoundException("Fornecedor não encontrado");
        }

        fornecedor.nome = dados.nome;
        fornecedor.cnpj = dados.cnpj;
        fornecedor.telefone = dados.telefone;
        fornecedor.email = dados.email;
        fornecedor.endereco = resolverEndereco(dados.endereco, fornecedor.id);

        return fornecedor;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(@PathParam("id") Long id) {
        Fornecedor fornecedor = Fornecedor.findById(id);
        if (fornecedor == null) {
            throw new NotFoundException("Fornecedor não encontrado");
        }
        if (!fornecedor.carnes.isEmpty()) {
            throw new WebApplicationException("Fornecedor possui carnes associadas", Response.Status.CONFLICT);
        }
        Endereco endereco = fornecedor.endereco;
        if (endereco != null) {
            endereco.fornecedor = null;
        }
        fornecedor.delete();
    }

    @GET
    @Path("/{id}/carnes")
    @Transactional
    public List<Carne> listarCarnes(@PathParam("id") Long id) {
        return new ArrayList<>(buscarPorId(id).carnes);
    }

    @PUT
    @Path("/{id}/carnes")
    @Transactional
    public List<Carne> definirCarnes(@PathParam("id") Long id, List<Long> ids) {
        if (ids == null) {
            throw new BadRequestException("A lista de carnes é obrigatória");
        }
        Fornecedor fornecedor = buscarPorId(id);
        List<Carne> carnes = new ArrayList<>();
        for (Long carneId : ids) {
            if (carneId == null) {
                throw new BadRequestException("IDs de carne não podem ser nulos");
            }
            Carne carne = Carne.findById(carneId);
            if (carne == null) {
                throw new NotFoundException("Carne " + carneId + " não encontrada");
            }
            if (!carnes.contains(carne)) {
                carnes.add(carne);
            }
        }
        fornecedor.carnes.clear();
        fornecedor.carnes.addAll(carnes);
        return new ArrayList<>(fornecedor.carnes);
    }

    private Endereco resolverEndereco(Endereco informado, Long fornecedorId) {
        if (informado == null) throw new BadRequestException("Endereço é obrigatório");
        if (informado.id != null) {
            Endereco endereco = Endereco.findById(informado.id);
            if (endereco == null) throw new NotFoundException("Endereço não encontrado");
            if (endereco.fornecedor != null && !endereco.fornecedor.id.equals(fornecedorId)) {
                throw new WebApplicationException("Endereço já está associado a outro fornecedor", Response.Status.CONFLICT);
            }
            return endereco;
        }
        informado.municipioReferencia = resolverMunicipio(informado.municipioReferencia);
        informado.persist();
        return informado;
    }

    private br.com.carnes.Municipio resolverMunicipio(br.com.carnes.Municipio informado) {
        if (informado == null) throw new BadRequestException("Município é obrigatório");
        if (informado.id == null) throw new BadRequestException("Município deve ser informado por ID");
        br.com.carnes.Municipio municipio = br.com.carnes.Municipio.findById(informado.id);
        if (municipio == null) throw new NotFoundException("Município não encontrado");
        return municipio;
    }
}