# Loja de Carnes - API

API REST de e-commerce em Java 25, Quarkus 3.40, Maven e PostgreSQL. Os recursos administrativos existentes (carnes, categorias, cortes, endereços, estados, fornecedores, lotes, marcas e municípios) foram mantidos e protegidos com papel `admin`. O catálogo público do e-commerce usa DTOs; conta, favoritos e pedidos usam papel `cliente`.

## Pré-requisitos

- JDK 25 e VS Code com extensão Java.
- PostgreSQL ativo.
- SMTP configurado para que a recuperação de senha envie e-mail.

No Windows, inicie o serviço PostgreSQL em `services.msc` (o nome inclui a versão instalada) e confirme que a porta está ouvindo:

```powershell
Test-NetConnection localhost -Port 5432
```

No DBeaver, conecte ao PostgreSQL em `localhost:5432`. Somente se ainda não existirem, crie os bancos; não remova nem recrie bancos que já tenham dados:

```sql
CREATE DATABASE loja_carnes;
CREATE DATABASE lojacarnes_test;
```

O perfil de testes aponta somente para `lojacarnes_test`. Configure o usuário/senha no ambiente antes dos comandos se não usar `postgres` sem senha.

## Executar no VS Code (PowerShell)

Abra a pasta do projeto no VS Code e, no terminal PowerShell:

```powershell
java .\scripts\GerarChavesJwt.java

$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "sua-senha-do-postgres"
$env:DB_URL = "jdbc:postgresql://localhost:5432/loja_carnes"
$env:JWT_PRIVATE_KEY = ".local/jwt/privateKey.pem"
$env:JWT_PUBLIC_KEY = ".local/jwt/publicKey.pem"
$env:ADMIN_EMAIL = "admin@seudominio.com"
$env:ADMIN_PASSWORD = "UmaSenhaDeAdminForteCom12Caracteres"

# Configure com os dados do seu provedor SMTP:
$env:MAIL_HOST = "smtp.seuprovedor.com"
$env:MAIL_PORT = "587"
$env:MAIL_USERNAME = "usuario-smtp"
$env:MAIL_PASSWORD = "senha-de-aplicativo"
$env:MAIL_FROM = "nao-responda@seudominio.com"
$env:MAIL_START_TLS = "REQUIRED"

.\mvnw.cmd quarkus:dev
```

O gerador não sobrescreve chaves existentes. A chave privada fica em `.local/`, diretório ignorado pelo Git; mantenha-a protegida e faça backup seguro. O token JWT expira em 15 minutos. O administrador inicial só é criado quando `ADMIN_EMAIL` e `ADMIN_PASSWORD` estão definidos; use credenciais fortes e não as versione.

Para executar sem e-mail configurado, a API inicia, mas pedidos de recuperação para contas existentes não poderão ser enviados até configurar SMTP. A API nunca retorna o token de redefinição no corpo HTTP; o token é enviado somente ao e-mail cadastrado e armazenado no banco somente como hash.

## Banco e testes

Na configuração normal, Hibernate atualiza o esquema (`schema-management.strategy=update`), sem apagar registros. Faça backup do banco antes de alterações de esquema. O perfil de testes também atualiza o esquema do banco `lojacarnes_test`, sem `drop-and-create`.

```powershell
.\mvnw.cmd test
```

Os testes usam um par RSA fixo exclusivo de `src/test/resources/security`; nunca o use fora de testes. O perfil de testes utiliza Mailer mock e cria um administrador de teste em `admin@example.test` / `SenhaAdminTest123!`. Esses valores não são aceitos pelo perfil normal.
Os fluxos de e-commerce podem deixar registros de teste no banco `lojacarnes_test`; mantenha `TEST_DB_URL`/`DB_URL` apontando para um banco descartável de testes, nunca para produção.

`mvn test` usa o banco de teste. O teste empacotado `GreetingResourceIT` é pulado por padrão (`skipITs=true`); se for habilitado com `.\mvnw.cmd verify -DskipITs=false`, ele inicia o perfil `prod`. Antes, aponte `DB_URL` para `lojacarnes_test` para não usar o banco normal:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/lojacarnes_test"
.\mvnw.cmd verify -DskipITs=false
```

### Conferência pelo DBeaver

Conecte usando o mesmo host, porta, banco e usuário definidos por `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`. No perfil normal o padrão é `localhost:5432/loja_carnes`; testes usam `localhost:5432/lojacarnes_test`, a menos que `TEST_DB_URL` seja definido. Confirme a conexão e liste tabelas/relacionamentos com consultas somente de leitura:

```sql
SELECT current_database(), current_schema(), inet_server_addr(), inet_server_port();

SELECT table_name
FROM information_schema.tables
WHERE table_schema = current_schema() AND table_type = 'BASE TABLE'
ORDER BY table_name;

SELECT tc.table_name, tc.constraint_name, tc.constraint_type,
       kcu.column_name, ccu.table_name AS tabela_referenciada,
       ccu.column_name AS coluna_referenciada
FROM information_schema.table_constraints tc
LEFT JOIN information_schema.key_column_usage kcu
       ON tc.constraint_catalog = kcu.constraint_catalog
      AND tc.table_name = kcu.table_name
      AND tc.constraint_name = kcu.constraint_name
      AND tc.constraint_schema = kcu.constraint_schema
LEFT JOIN information_schema.constraint_column_usage ccu
       ON tc.constraint_catalog = ccu.constraint_catalog
      AND tc.constraint_name = ccu.constraint_name
      AND tc.constraint_schema = ccu.constraint_schema
WHERE tc.table_schema = current_schema()
ORDER BY tc.table_name, tc.constraint_type, tc.constraint_name;
```

O projeto não inclui migrações versionadas: `update` pode acrescentar/ajustar o esquema, mas não substitui uma revisão de migração. Não foi incluído SQL destrutivo nem é necessário executar `DROP`, `TRUNCATE` ou recriar o banco. Se uma diferença de esquema for encontrada, faça backup e revise o SQL de migração no DBeaver antes de aplicá-lo.

### Logs e modelagem

O log usa JBoss Logging/Quarkus. Cada requisição REST registra método, caminho sem query string e status; a duração é incluída quando capturada. Respostas 4xx são `WARN` e 5xx `ERROR`. Inicialização e perfil do login bem-sucedido são registrados; falhas de login são registradas sem e-mail. Compras registram confirmação e atualização de estoque, sem dados pessoais, senhas, tokens, cabeçalhos ou corpo HTTP.

`src/modelagem/diagramaUML-atual.puml` documenta as entidades e associações encontradas no código. Os diagramas anteriores (`diagramaUML.svg` e `digramaUML.png`) foram preservados. Usuário é uma entidade única; cliente/admin é discriminado pelo atributo `perfil`, e JWT não é persistido como entidade.

## Rotas

Todas as rotas abaixo usam a base `http://localhost:8080`. Corpos e respostas JSON usam UTF-8.

### Autenticação e conta

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | `/auth/registrar` | Público | Cadastro simples de cliente |
| POST | `/auth/registrar/completo` | Público | Cadastro de cliente com endereço |
| POST | `/auth/login` | Público | Login de cliente ou administrador; o JWT informa o perfil |
| POST | `/auth/esqueci-senha` | Público | Solicita e-mail de redefinição |
| POST | `/auth/redefinir-senha` | Público | Redefine senha com token de uso único |
| GET/PUT | `/me` | `cliente` | Consultar/editar nome, e-mail e telefone |
| PUT | `/me/senha` | `cliente` | Alterar senha mediante senha atual |
| GET/POST | `/me/enderecos` | `cliente` | Listar/adicionar endereços próprios |
| DELETE | `/me/enderecos/{id}` | `cliente` | Remover endereço próprio |

O cadastro público sempre cria clientes. Administradores são provisionados somente pela configuração de ambiente, nunca por cadastro público.

Para testar compra no Postman, primeiro autentique o administrador e crie os dados-base:

1. `POST /estados` — `{ "nome": "São Paulo", "sigla": "SP" }`.
2. `POST /municipios` — `{ "nome": "São Paulo", "estado": { "id": 1 } }`; substitua `1` pelo ID retornado.
3. `POST /carnes` — `{ "nome": "Picanha", "descricao": "Picanha bovina", "preco": 64.90, "unidade": "kg", "peso": 1.0, "municipio": { "id": 1 } }`.
4. `POST /lotes` — `{ "codigo": "LOTE-001", "dataValidade": "2030-12-31", "quantidade": 20, "carne": { "id": 1 } }`; use a validade futura e os IDs retornados.

Use Bearer Token `adminToken` nesses quatro requests. O exemplo de compra exige estoque válido; o catálogo público não lista produtos desativados.

### Catálogo e compras

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| GET | `/loja/produtos?q=termo` | Público | Busca produtos ativos em DTO |
| GET | `/loja/produtos/{id}` | Público | Detalhe de produto em DTO |
| GET | `/loja/favoritos` | `cliente` | Listar favoritos |
| POST/DELETE | `/loja/favoritos/{carneId}` | `cliente` | Adicionar/remover favorito |
| POST | `/loja/compras` | `cliente` | Criar pedido e baixar lotes válidos por vencimento |
| GET | `/loja/compras` | `cliente` | Histórico do próprio cliente |
| POST | `/pagamentos` | `cliente` | Registrar pagamento simulado para um pedido próprio |
| GET | `/pagamentos` | `cliente` | Listar os pagamentos dos próprios pedidos |
| GET | `/pagamentos/{id}` | `cliente` | Consultar um pagamento próprio |

A compra exige endereço pertencente ao cliente, produtos ativos e estoque suficiente em lotes não vencidos. Não há integração de pagamento; a compra é confirmada ao persistir o pedido. O total e os preços unitários são registrados no pedido.
O pagamento é simulado e aprovado pelo total do pedido, sem gateway externo. Envie `POST /pagamentos` com `{ "pedidoId": 1 }`; o pedido precisa pertencer ao cliente autenticado. Cada pedido aceita no máximo um pagamento, e consultas também ficam limitadas aos pedidos do cliente. A API documenta essas rotas no OpenAPI (`/q/openapi`) e Swagger UI (`/q/swagger-ui`).

### Administração

CRUD protegido por JWT de administrador: `/carnes`, `/categorias`, `/cortes`, `/enderecos`, `/estados`, `/fornecedores`, `/lotes`, `/marcas` e `/municipios`. Cada recurso aceita os métodos CRUD já existentes (GET lista, GET `/{id}`, POST, PUT `/{id}`, DELETE `/{id}`). Os relacionamentos e bloqueios de exclusão por dependências foram preservados.

## Exemplos para Postman

Crie variáveis `baseUrl` (`http://localhost:8080`), `clienteToken`, `adminToken`, `municipioId`, `carneId` e `enderecoId`.

1. **Criar cliente** — `POST {{baseUrl}}/auth/registrar`, JSON:

```json
{
  "nome": "Cliente de Teste",
  "email": "cliente@example.com",
  "senha": "SenhaForte123!",
  "telefone": "11999999999"
}
```

Guarde `accessToken` como `clienteToken`. Para cadastro completo, use `POST /auth/registrar/completo` e inclua:

```json
"endereco": {
  "logradouro": "Rua A",
  "numero": "10",
  "bairro": "Centro",
  "cep": "01000-000",
  "municipioId": {{municipioId}}
}
```

2. **Login** — `POST {{baseUrl}}/auth/login`:

```json
{ "email": "cliente@example.com", "senha": "SenhaForte123!" }
```

Para administrador, use o e-mail/senha configurados em `ADMIN_EMAIL` e `ADMIN_PASSWORD`; salve o token como `adminToken`.

3. **Pesquisar catálogo** — `GET {{baseUrl}}/loja/produtos?q=picanha`; detalhe: `GET {{baseUrl}}/loja/produtos/{{carneId}}`.

4. **Favorito** — selecione Authorization > Bearer Token com `clienteToken`; `POST {{baseUrl}}/loja/favoritos/{{carneId}}`, depois `GET {{baseUrl}}/loja/favoritos`.

5. **Endereço** — `POST {{baseUrl}}/me/enderecos` com `clienteToken`:

```json
{
  "logradouro": "Rua B",
  "numero": "25",
  "bairro": "Centro",
  "cep": "01000-000",
  "municipioId": {{municipioId}}
}
```

Use o `id` da resposta como `enderecoId`.

6. **Comprar** — `POST {{baseUrl}}/loja/compras` com `clienteToken`:

```json
{
  "enderecoId": {{enderecoId}},
  "itens": [
    { "carneId": {{carneId}}, "quantidade": 1.5 }
  ]
}
```

7. **Histórico e perfil** — `GET {{baseUrl}}/loja/compras`, `GET {{baseUrl}}/me`; altere dados via `PUT /me` e senha via `PUT /me/senha`.

8. **Pagamento simulado** — envie `POST {{baseUrl}}/pagamentos` com `clienteToken` e o identificador retornado na compra:

```json
{ "pedidoId": 1 }
```

Consulte com `GET {{baseUrl}}/pagamentos` ou `GET {{baseUrl}}/pagamentos/{id}`. Um segundo registro para o mesmo pedido retorna HTTP 409.

9. **Recuperação** — `POST /auth/esqueci-senha` com `{ "email": "cliente@example.com" }`. Copie o token do e-mail recebido e envie `POST /auth/redefinir-senha`:

```json
{ "token": "token-recebido-por-email", "novaSenha": "OutraSenha123!" }
```

10. **CRUD administrativo** — selecione Bearer Token `adminToken`; por exemplo, `GET {{baseUrl}}/carnes` ou `POST {{baseUrl}}/categorias` com `{ "nome": "Cortes especiais", "descricao": "..." }`. Sem token válido, rotas administrativas e de cliente retornam 401; token com papel inadequado retorna 403.

## Keycloak

A aplicação usa JWT próprio assinado com RSA. A integração OIDC/Keycloak foi avaliada, mas não foi mantida: sem um servidor/realm disponível, o Dev Services OIDC automático interferiu na validação dos tokens do perfil principal. Para preservar a autenticação JWT funcional e testada, Keycloak fica pendente até haver um realm real para configurar e validar (emissão de tokens, papéis e vínculo de contas locais). A pontuação extra não deve ser considerada concluída.
