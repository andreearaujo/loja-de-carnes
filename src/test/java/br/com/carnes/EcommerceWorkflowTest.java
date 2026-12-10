package br.com.carnes;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.inject.Inject;
import jakarta.transaction.UserTransaction;

import org.junit.jupiter.api.Test;

import io.quarkus.mailer.Mail;
import io.quarkus.mailer.MockMailbox;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class EcommerceWorkflowTest {

    @Inject
    UserTransaction transaction;

    @Inject
    MockMailbox mailbox;

    @Test
    void customerCanAuthenticateManageWishlistAndPlaceOrders() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        long[] productFixture = criarProdutoComEstoque(suffix);

        given().get("/loja/produtos").then().statusCode(200);
        given().queryParam("q", "Carne " + suffix).get("/loja/produtos")
                .then().statusCode(200)
                .body("[0].id", equalTo((int) productFixture[1]))
                .body("[0].nome", equalTo("Carne " + suffix));
        given().get("/carnes").then().statusCode(401);
        given().get("/loja/favoritos").then().statusCode(401);

        Map<String, Object> registration = Map.of(
                "nome", "Cliente " + suffix,
                "email", suffix + "@example.test",
                "senha", "SenhaForte123!");
        given().contentType("application/json").body(registration)
                .post("/auth/registrar").then().statusCode(201).body("accessToken", notNullValue());

        String token = login(suffix + "@example.test", "SenhaForte123!");
        given().auth().oauth2(token).get("/me")
                .then().statusCode(200).body("email", equalTo(suffix + "@example.test"));
        given().auth().oauth2(token).get("/carnes").then().statusCode(403);
        given().auth().oauth2(token).get("/loja/produtos/{id}", productFixture[1])
                .then().statusCode(200).body("id", is((int) productFixture[1]));

        String cadastroCompletoEmail = "completo-" + suffix + "@example.test";
        String cadastroCompletoToken = given().contentType("application/json").body(Map.of(
                "nome", "Cadastro completo " + suffix,
                "email", cadastroCompletoEmail,
                "senha", "SenhaForte123!",
                "endereco", Map.of(
                        "logradouro", "Avenida Completa",
                        "numero", "45",
                        "bairro", "Centro",
                        "cep", "02000-000",
                        "municipioId", productFixture[0])))
                .post("/auth/registrar/completo").then().statusCode(201)
                .extract().jsonPath().getString("accessToken");
        given().auth().oauth2(cadastroCompletoToken).get("/me/enderecos")
                .then().statusCode(200).body("size()", equalTo(1));

        given().auth().oauth2(token).post("/loja/favoritos/{id}", productFixture[1]).then().statusCode(204);
        given().auth().oauth2(token).get("/loja/favoritos")
                .then().statusCode(200).body("id", org.hamcrest.Matchers.hasItem((int) productFixture[1]));
        given().auth().oauth2(token).delete("/loja/favoritos/{id}", productFixture[1]).then().statusCode(204);

        long enderecoId = given().auth().oauth2(token).contentType("application/json").body(Map.of(
                "logradouro", "Rua do Cliente",
                "numero", "123",
                "bairro", "Centro",
                "cep", "01000-000",
                "municipioId", productFixture[0]))
                .post("/me/enderecos").then().statusCode(201).extract().jsonPath().getLong("id");
        given().auth().oauth2(token).get("/me/enderecos").then().statusCode(200);

        Map<String, Object> purchase = Map.of(
                "enderecoId", enderecoId,
                "itens", java.util.List.of(Map.of("carneId", productFixture[1], "quantidade", 2)));
        given().auth().oauth2(token).contentType("application/json").body(purchase)
                .post("/loja/compras").then().statusCode(201)
                .body("total", equalTo(25.0f))
                .body("itens[0].quantidade", equalTo(2));
        given().auth().oauth2(token).get("/loja/compras")
                .then().statusCode(200).body("size()", equalTo(1));

        given().auth().oauth2(token).contentType("application/json")
                .body(Map.of("enderecoId", enderecoId,
                        "itens", java.util.List.of(Map.of("carneId", productFixture[1], "quantidade", 4))))
                .post("/loja/compras").then().statusCode(409);

        given().auth().oauth2(token).contentType("application/json").body(Map.of(
                "nome", "Cliente atualizado " + suffix,
                "email", suffix + "@example.test",
                "telefone", "11999999999"))
                .put("/me").then().statusCode(200).body("nome", equalTo("Cliente atualizado " + suffix));
        given().auth().oauth2(token).get("/me")
                .then().statusCode(200).body("email", equalTo(suffix + "@example.test"));
        given().auth().oauth2(token).contentType("application/json")
                .body(Map.of("senhaAtual", "SenhaForte123!", "novaSenha", "OutraSenha123!"))
                .put("/me/senha").then().statusCode(204);
        given().contentType("application/json").body(Map.of(
                "email", suffix + "@example.test", "senha", "SenhaForte123!"))
                .post("/auth/login").then().statusCode(401);
        login(suffix + "@example.test", "OutraSenha123!");

        transaction.begin();
        Lote lote = Lote.findById(productFixture[2]);
        assertEquals(0, lote.quantidade.compareTo(new BigDecimal("3.00")));
        transaction.commit();
    }

    @Test
    void configuredAdministratorReceivesAdminRoleFromJwt() {
        String token = login("admin@example.test", "SenhaAdminTest123!");
        given().auth().oauth2(token).get("/estados").then().statusCode(200);
        given().auth().oauth2(token).get("/me").then().statusCode(403);
    }

    @Test
    void customerCannotAccessAnotherCustomersAddressOrPurchaseHistory() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        long[] fixture = criarProdutoComEstoque(suffix);
        String tokenA = registrarCliente("cliente-a-" + suffix + "@example.test");
        String tokenB = registrarCliente("cliente-b-" + suffix + "@example.test");

        long enderecoId = given().auth().oauth2(tokenA).contentType("application/json").body(Map.of(
                "logradouro", "Rua Particular",
                "numero", "10",
                "bairro", "Centro",
                "cep", "01000-000",
                "municipioId", fixture[0]))
                .post("/me/enderecos").then().statusCode(201).extract().jsonPath().getLong("id");

        given().auth().oauth2(tokenB).get("/me/enderecos").then().statusCode(200).body("size()", equalTo(0));
        given().auth().oauth2(tokenB).delete("/me/enderecos/{id}", enderecoId).then().statusCode(404);
        given().auth().oauth2(tokenB).contentType("application/json").body(Map.of(
                "enderecoId", enderecoId,
                "itens", java.util.List.of(Map.of("carneId", fixture[1], "quantidade", 1))))
                .post("/loja/compras").then().statusCode(404);
        given().auth().oauth2(tokenB).get("/loja/compras").then().statusCode(200).body("size()", equalTo(0));
    }

    @Test
    void customerCanRegisterAndQueryOnlyOneSimulatedPaymentPerOwnOrder() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        long[] fixture = criarProdutoComEstoque(suffix);
        String tokenA = registrarCliente("pagamento-a-" + suffix + "@example.test");
        String tokenB = registrarCliente("pagamento-b-" + suffix + "@example.test");

        long enderecoId = given().auth().oauth2(tokenA).contentType("application/json").body(Map.of(
                "logradouro", "Rua do Pagamento",
                "numero", "10",
                "bairro", "Centro",
                "cep", "01000-000",
                "municipioId", fixture[0]))
                .post("/me/enderecos").then().statusCode(201).extract().jsonPath().getLong("id");
        long pedidoId = given().auth().oauth2(tokenA).contentType("application/json").body(Map.of(
                "enderecoId", enderecoId,
                "itens", java.util.List.of(Map.of("carneId", fixture[1], "quantidade", 1))))
                .post("/loja/compras").then().statusCode(201).extract().jsonPath().getLong("id");

        given().contentType("application/json").post("/pagamentos").then().statusCode(401);
        given().auth().oauth2(tokenB).contentType("application/json")
                .body(Map.of("pedidoId", pedidoId))
                .post("/pagamentos").then().statusCode(404);
        given().auth().oauth2(tokenA).contentType("application/json")
                .body(Map.of("pedidoId", pedidoId))
                .post("/pagamentos").then().statusCode(201)
                .body("pedidoId", equalTo((int) pedidoId))
                .body("valor", equalTo(12.5f))
                .body("status", equalTo("APROVADO"));
        long pagamentoId = given().auth().oauth2(tokenA).get("/pagamentos")
                .then().statusCode(200).body("size()", equalTo(1))
                .extract().jsonPath().getLong("[0].id");
        given().auth().oauth2(tokenA).contentType("application/json")
                .body(Map.of("pedidoId", pedidoId))
                .post("/pagamentos").then().statusCode(409);
        given().auth().oauth2(tokenA).get("/pagamentos/{id}", pagamentoId)
                .then().statusCode(200).body("pedidoId", equalTo((int) pedidoId));
        given().auth().oauth2(tokenB).get("/pagamentos/{id}", pagamentoId).then().statusCode(404);
        given().auth().oauth2(tokenB).get("/pagamentos").then().statusCode(200).body("size()", equalTo(0));
    }

    @Test
    void passwordRecoveryDeliversSingleUseTokenByEmail() {
        String suffix = Long.toString(System.nanoTime());
        String email = suffix + "@example.test";
        given().contentType("application/json").body(Map.of(
                "nome", "Recuperação " + suffix,
                "email", email,
                "senha", "SenhaInicial123!"))
                .post("/auth/registrar").then().statusCode(201);

        mailbox.clear();
        String response = given().contentType("application/json")
                .body(Map.of("email", email))
                .post("/auth/esqueci-senha").then().statusCode(202)
                .extract().asString();
        assertFalse(response.contains("token"));

        Mail mensagem = mailbox.getMailsSentTo(email).get(0);
        Matcher matcher = Pattern.compile("token=([0-9a-f]{64})").matcher(mensagem.getText());
        assertTrue(matcher.find());
        String token = matcher.group(1);

        given().contentType("application/json").body(Map.of(
                "token", token,
                "novaSenha", "SenhaNova123!"))
                .post("/auth/redefinir-senha").then().statusCode(204);
        given().contentType("application/json").body(Map.of(
                "token", token,
                "novaSenha", "SenhaReutilizada123!"))
                .post("/auth/redefinir-senha").then().statusCode(404);
        given().contentType("application/json")
                .body(Map.of("email", email, "senha", "SenhaInicial123!"))
                .post("/auth/login").then().statusCode(401);
        login(email, "SenhaNova123!");
    }

    private String login(String email, String senha) {
        return given().contentType("application/json")
                .body(Map.of("email", email, "senha", senha))
                .post("/auth/login").then().statusCode(200)
                .body("tokenType", equalTo("Bearer"))
                .extract().jsonPath().getString("accessToken");
    }

    private String registrarCliente(String email) {
        return given().contentType("application/json").body(Map.of(
                "nome", "Cliente de isolamento",
                "email", email,
                "senha", "SenhaForte123!"))
                .post("/auth/registrar").then().statusCode(201)
                .extract().jsonPath().getString("accessToken");
    }

    private long[] criarProdutoComEstoque(String suffix) throws Exception {
        transaction.begin();
        Estado estado = new Estado();
        estado.nome = "Estado " + suffix;
        estado.sigla = "TST";
        estado.persist();

        Municipio municipio = new Municipio();
        municipio.nome = "Município " + suffix;
        municipio.estado = estado;
        municipio.persist();

        Carne carne = new Carne();
        carne.nome = "Carne " + suffix;
        carne.descricao = "Produto para teste de e-commerce";
        carne.preco = new BigDecimal("12.50");
        carne.unidade = "kg";
        carne.status = true;
        carne.municipio = municipio;
        carne.persist();

        Lote lote = new Lote();
        lote.codigo = "LOTE-" + suffix;
        lote.dataValidade = LocalDate.now().plusDays(30);
        lote.quantidade = new BigDecimal("5.00");
        lote.carne = carne;
        lote.persist();
        long[] ids = { municipio.id, carne.id, lote.id };
        transaction.commit();
        return ids;
    }
}
