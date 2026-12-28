# TESTES — Sistema de Gestão de Chamados Técnicos

API REST para abrir, acompanhar e fechar chamados técnicos, organizados por categoria. É um projeto de estudo com foco em **testes automatizados** em Java.

## Tecnologias

- Java 21 e Spring Boot 4.1
- Spring Data JPA e MySQL 8
- Spring Security com JWT
- JUnit 5, Mockito, AssertJ e MockMvc
- Maven e Docker Compose

## Como executar

Pré-requisitos: JDK 21 e Docker.

```bash
git clone https://github.com/elimarafonso/Testes-em-API-REST-Java.git
cd Testes-em-API-REST-Java

# Sobe o MySQL na porta 3307
docker compose up -d mysql

cd TESTES-techdesk-chamados-api
./mvnw spring-boot:run
```

No PowerShell ou no Prompt de Comando, use `.\mvnw.cmd` no lugar de `./mvnw`.

A API fica disponível em `http://localhost:8080`. As tabelas são criadas automaticamente na primeira execução.

> As credenciais do `docker-compose.yml` e do `application.yaml` servem apenas para desenvolvimento local.

## Como rodar os testes

Os testes não precisam do banco de dados. Dentro de `TESTES-techdesk-chamados-api`:

```bash
# Todos os testes
./mvnw test

# Uma classe
./mvnw test -Dtest=ChamadoServiceTest

# Um único teste
./mvnw test -Dtest=ChamadoServiceTest#deveCriarUmChamado
```

| Classe | O que testa |
|---|---|
| `ChamadoServiceTest` | Regras de negócio dos chamados, com repositories simulados |
| `CategoriaServiceTest` | Regras de negócio das categorias, com repositories simulados |
| `AuthControllerTest` | Login e registro via HTTP, com a autenticação real do Spring Security |

### Testes de mutação (PIT)

O PIT altera o código dos services de propósito e verifica se os testes percebem:

```bash
./mvnw test-compile pitest:mutationCoverage
```

Mantenha o `test-compile`: sem o projeto compilado, o PIT falha com "No mutations found". O relatório fica em `target/pit-reports/index.html`.

## Autenticação

Só o registro e o login são públicos. As outras rotas exigem um token, válido por 2 horas.

1. Registre um usuário em `POST /api/auth/register`:

   ```json
   { "login": "maria", "senha": "minha-senha" }
   ```

2. Envie os mesmos dados para `POST /api/auth/login` e copie o `token` da resposta.

3. Envie o token no cabeçalho das demais requisições:

   ```
   Authorization: Bearer <token>
   ```

## Endpoints

### Autenticação

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/auth/register` | Registra um usuário |
| POST | `/api/auth/login` | Retorna o token |

### Categorias

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/categoria` | Cria uma categoria |
| GET | `/api/categoria` | Lista as categorias |
| GET | `/api/categoria/{id}` | Busca uma categoria |
| GET | `/api/categoria/{id}/chamados` | Lista os chamados da categoria |
| PATCH | `/api/categoria/{id}` | Atualiza o nome |
| DELETE | `/api/categoria/{id}` | Exclui, se não houver chamados associados |

### Chamados

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/chamado` | Abre um chamado |
| POST | `/api/chamado/lote` | Abre vários chamados |
| GET | `/api/chamado` | Lista os chamados |
| GET | `/api/chamado/{id}` | Busca um chamado |
| PATCH | `/api/chamado/{id}` | Atualiza só os campos enviados |
| PATCH | `/api/chamado/{id}/status?status=FECHADO` | Atualiza o status |
| DELETE | `/api/chamado/{id}` | Exclui um chamado |
| DELETE | `/api/chamado?ids=1,2,3` | Exclui vários chamados |

Os status possíveis são `ABERTO`, `EM_ANDAMENTO`, `RESOLVIDO` e `FECHADO`.

Exemplo para abrir um chamado, com uma categoria já criada:

```json
{
  "titulo": "Impressora não liga",
  "descricao": "Não consigo ligar a impressora",
  "categoriaId": 1
}
```

### Status da API

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/status` | Confirma que a API está no ar (também exige token) |

## Material de estudo

A pasta [`LEITURA`](LEITURA) contém um PDF sobre testes em Java baseado neste projeto.
