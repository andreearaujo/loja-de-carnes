package br.com.carnes;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestSecurity(user = "test-admin", roles = "admin")
class AdminCrudResourceTest {

    @Test
    void administrativeCrudAndRelationshipsStayConsistent() {
        String suffix = Long.toString(System.nanoTime());

        long estadoId = create("/estados", Map.of("nome", "Estado " + suffix, "sigla", "T1"));
        listAndFind("/estados", estadoId);
        given().contentType("application/json").body(Map.of("nome", "Município sem estado"))
                .post("/municipios").then().statusCode(400);
        given().contentType("application/json").body(Map.of("nome", "Estado atualizado " + suffix, "sigla", "T2"))
                .put("/estados/{id}", estadoId).then().statusCode(200).body("sigla", is("T2"));

        long municipioId = create("/municipios", Map.of("nome", "Município " + suffix, "estado", Map.of("id", estadoId)));
        listAndFind("/municipios", municipioId);
        given().contentType("application/json").body(Map.of("logradouro", "Endereço sem município"))
                .post("/enderecos").then().statusCode(400);
        given().contentType("application/json").body(Map.of("nome", "Município atualizado " + suffix, "estado", Map.of("id", estadoId)))
                .put("/municipios/{id}", municipioId).then().statusCode(200).body("nome", is("Município atualizado " + suffix));

        Map<String, Object> address = new HashMap<>();
        address.put("logradouro", "Rua de teste");
        address.put("numero", "10");
        address.put("bairro", "Centro");
        address.put("cep", "00000-000");
        address.put("municipio", "Texto legado");
        address.put("estado", "T2");
        address.put("municipioReferencia", Map.of("id", municipioId));
        long enderecoId = create("/enderecos", address);
        listAndFind("/enderecos", enderecoId);
        given().contentType("application/json").body(Map.of("nome", "Fornecedor sem endereço"))
                .post("/fornecedores").then().statusCode(400);
        given().contentType("application/json").body(Map.of(
                "nome", "Fornecedor com endereço sem município",
                "endereco", Map.of("logradouro", "Rua sem município")))
                .post("/fornecedores").then().statusCode(400);
        address.put("numero", "11");
        given().contentType("application/json").body(address).put("/enderecos/{id}", enderecoId)
                .then().statusCode(200).body("numero", is("11"));

        long fornecedorId = create("/fornecedores", Map.of(
                "nome", "Fornecedor " + suffix,
                "cnpj", "CNPJ-" + suffix,
                "telefone", "0000",
                "email", suffix + "@example.test",
                "endereco", Map.of("id", enderecoId)));
        listAndFind("/fornecedores", fornecedorId);
        Map<String, Object> fornecedorAtualizado = new HashMap<>();
        fornecedorAtualizado.put("nome", "Fornecedor atualizado " + suffix);
        fornecedorAtualizado.put("cnpj", "CNPJ-" + suffix);
        fornecedorAtualizado.put("telefone", "1111");
        fornecedorAtualizado.put("email", suffix + "@example.test");
        fornecedorAtualizado.put("endereco", Map.of("id", enderecoId));
        given().contentType("application/json").body(fornecedorAtualizado).put("/fornecedores/{id}", fornecedorId)
                .then().statusCode(200).body("nome", is("Fornecedor atualizado " + suffix));
        given().contentType("application/json").body(Map.of(
                "nome", "Fornecedor com endereço ocupado " + suffix,
                "cnpj", "DUPLICADO-" + suffix,
                "endereco", Map.of("id", enderecoId)))
                .post("/fornecedores").then().statusCode(409);

        long fornecedorComEnderecoNovoId = create("/fornecedores", Map.of(
                "nome", "Fornecedor com endereço novo " + suffix,
                "cnpj", "NOVO-" + suffix,
                "endereco", Map.of(
                        "logradouro", "Avenida de teste",
                        "numero", "20",
                        "bairro", "Centro",
                        "municipioReferencia", Map.of("id", municipioId))));
        long enderecoNovoId = given().get("/fornecedores/{id}", fornecedorComEnderecoNovoId)
                .then().statusCode(200).extract().jsonPath().getLong("endereco.id");
        given().get("/enderecos/{id}", enderecoNovoId).then().statusCode(200);

        long categoriaId = create("/categorias", Map.of("nome", "Categoria " + suffix, "descricao", "Teste"));
        listAndFind("/categorias", categoriaId);
        given().contentType("application/json").body(Map.of("nome", "Categoria atualizada " + suffix, "descricao", "Atualizada"))
                .put("/categorias/{id}", categoriaId).then().statusCode(200).body("descricao", is("Atualizada"));

        long marcaId = create("/marcas", Map.of("nome", "Marca " + suffix, "descricao", "Teste"));
        listAndFind("/marcas", marcaId);
        given().contentType("application/json").body(Map.of("nome", "Marca atualizada " + suffix, "descricao", "Atualizada"))
                .put("/marcas/{id}", marcaId).then().statusCode(200).body("nome", is("Marca atualizada " + suffix));

        long corteId = create("/cortes", Map.of("nome", "Corte " + suffix));
        listAndFind("/cortes", corteId);
        given().contentType("application/json").body(Map.of("nome", "Corte atualizado " + suffix))
                .put("/cortes/{id}", corteId).then().statusCode(200).body("nome", is("Corte atualizado " + suffix));

        Map<String, Object> carne = new HashMap<>();
        carne.put("nome", "Carne " + suffix);
        carne.put("descricao", "Teste");
        carne.put("preco", new BigDecimal("12.50"));
        carne.put("unidade", "kg");
        carne.put("status", true);
        carne.put("peso", new BigDecimal("1.25"));
        carne.put("marca", Map.of("id", marcaId));
        carne.put("corte", Map.of("id", corteId));
        carne.put("municipio", Map.of("id", municipioId));
        long carneId = create("/carnes", carne);
        listAndFind("/carnes", carneId);
        carne.put("nome", "Carne atualizada " + suffix);
        given().contentType("application/json").body(carne).put("/carnes/{id}", carneId)
                .then().statusCode(200).body("nome", is("Carne atualizada " + suffix));

        long carneLegadaId = create("/carnes", Map.of(
                "nome", "Picanha legada " + suffix,
                "municipio", Map.of("id", municipioId)));
        given().get("/carnes/{id}", carneLegadaId).then().statusCode(200)
                .body("marca", is((Object) null))
                .body("corte", is((Object) null));
        given().contentType("application/json").body(Map.of(
                "nome", "Picanha associada " + suffix,
                "marca", Map.of("id", marcaId),
                "corte", Map.of("id", corteId),
                "municipio", Map.of("id", municipioId)))
                .put("/carnes/{id}", carneLegadaId).then().statusCode(200)
                .body("nome", is("Picanha associada " + suffix));

        given().contentType("application/json").body(List.of(categoriaId))
                .put("/carnes/{id}/categorias", carneId).then().statusCode(200).body("id", hasItem((int) categoriaId));
        given().get("/carnes/{id}/categorias", carneId).then().statusCode(200).body("id", hasItem((int) categoriaId));
        given().contentType("application/json").body(List.of(Long.MAX_VALUE))
                .put("/carnes/{id}/categorias", carneId).then().statusCode(404);
        given().contentType("application/json").body(List.of(carneId))
                .put("/fornecedores/{id}/carnes", fornecedorId).then().statusCode(200).body("id", hasItem((int) carneId));
        given().get("/fornecedores/{id}/carnes", fornecedorId).then().statusCode(200).body("id", hasItem((int) carneId));

        long loteId = create("/lotes", Map.of(
                "codigo", "LOTE-" + suffix,
                "dataValidade", "2030-01-01",
                "quantidade", new BigDecimal("10.00"),
                "carne", Map.of("id", carneId)));
        given().contentType("application/json").body(Map.of(
                "codigo", "LOTE-SEM-CARNE-" + suffix,
                "dataValidade", "2030-01-01",
                "quantidade", new BigDecimal("1.00")))
                .post("/lotes").then().statusCode(400);
        given().contentType("application/json").body(Map.of(
                "codigo", "LOTE-INVALIDO-" + suffix,
                "dataValidade", "2030-01-01",
                "quantidade", new BigDecimal("1.00"),
                "carne", Map.of("id", Long.MAX_VALUE)))
                .post("/lotes").then().statusCode(404);
        listAndFind("/lotes", loteId);
        given().contentType("application/json").body(Map.of(
                "codigo", "LOTE-ATUALIZADO-" + suffix,
                "dataValidade", "2031-01-01",
                "quantidade", new BigDecimal("12.00"),
                "carne", Map.of("id", carneId)))
                .put("/lotes/{id}", loteId).then().statusCode(200).body("codigo", is("LOTE-ATUALIZADO-" + suffix));

        assertConflict("/estados/{id}", estadoId);
        assertConflict("/municipios/{id}", municipioId);
        assertConflict("/enderecos/{id}", enderecoId);
        assertConflict("/fornecedores/{id}", fornecedorId);
        assertConflict("/categorias/{id}", categoriaId);
        assertConflict("/marcas/{id}", marcaId);
        assertConflict("/cortes/{id}", corteId);
        assertConflict("/carnes/{id}", carneId);

        given().contentType("application/json").body(List.of()).put("/fornecedores/{id}/carnes", fornecedorId).then().statusCode(200);
        given().contentType("application/json").body(List.of()).put("/carnes/{id}/categorias", carneId).then().statusCode(200);
        given().delete("/lotes/{id}", loteId).then().statusCode(204);
        given().delete("/carnes/{id}", carneLegadaId).then().statusCode(204);
        given().delete("/carnes/{id}", carneId).then().statusCode(204);
        given().delete("/categorias/{id}", categoriaId).then().statusCode(204);
        given().delete("/marcas/{id}", marcaId).then().statusCode(204);
        given().delete("/cortes/{id}", corteId).then().statusCode(204);

        fornecedorAtualizado.put("endereco", null);
        given().contentType("application/json").body(fornecedorAtualizado).put("/fornecedores/{id}", fornecedorId).then().statusCode(400);
        given().delete("/fornecedores/{id}", fornecedorId).then().statusCode(204);
        given().delete("/enderecos/{id}", enderecoId).then().statusCode(204);
        given().delete("/fornecedores/{id}", fornecedorComEnderecoNovoId).then().statusCode(204);
                Response enderecoDelete = given().delete("/enderecos/{id}", enderecoNovoId);
                if (enderecoDelete.statusCode() != 204) {
                        throw new AssertionError("Falha ao excluir endereço: HTTP " + enderecoDelete.statusCode() + " - " + enderecoDelete.asString());
                }
        given().delete("/municipios/{id}", municipioId).then().statusCode(204);
        given().delete("/estados/{id}", estadoId).then().statusCode(204);
    }

    private long create(String path, Object body) {
        return given().contentType("application/json").body(body).post(path)
                .then().statusCode(200).extract().jsonPath().getLong("id");
    }

    private void listAndFind(String path, long id) {
        given().get(path).then().statusCode(200).body("id", hasItem((int) id));
        given().get(path + "/{id}", id).then().statusCode(200).body("id", is((int) id));
    }

    private void assertConflict(String path, long id) {
        given().delete(path, id).then().statusCode(409);
    }
}