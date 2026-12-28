# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Visão geral

TechDesk: API REST de gestão de chamados técnicos, usada como projeto de estudo de testes automatizados. Java 21, Spring Boot 4.1, Spring Data JPA, MySQL e Spring Security com JWT. O projeto Maven fica em `TESTES-techdesk-chamados-api/`, não na raiz do repositório.

Código, comentários, nomes de testes e mensagens de commit são em português.

## Comandos

O `docker-compose.yml` fica na raiz; os comandos Maven rodam dentro de `TESTES-techdesk-chamados-api/` (no PowerShell/cmd, use `.\mvnw.cmd`).

```bash
docker compose up -d mysql       # MySQL na porta 3307 do host (não 3306)
./mvnw spring-boot:run           # API em http://localhost:8080; requer o MySQL
./mvnw test                      # não requer banco
./mvnw test -Dtest=ChamadoServiceTest
./mvnw test -Dtest=ChamadoServiceTest#deveCriarUmChamado
./mvnw clean package
./mvnw test-compile pitest:mutationCoverage   # PIT (só services); sem compilar antes, falha com "No mutations found"
```

O compose também sobe um RabbitMQ, que a aplicação ainda não usa. Não há linter configurado.

O `pom.xml` passa ao surefire um `-javaagent` com a versão do `byte-buddy-agent` fixa no caminho. Ao atualizar o Spring Boot, confira se essa versão ainda é a que o Maven baixa; se não for, a JVM dos testes não inicia.

## Arquitetura

O pacote base `com.techdesk.techdesk` é organizado por domínio (`chamados`, `categorias`, `usuarios`, `tecnicos`), cada um com suas subcamadas (`controller`, `service`, `repository`, `entity`, `dto`, `exception`). `security` e `exception` são transversais.

- **Chamados e categorias dependem um do outro.** `ChamadoService` usa `CategoriaRepository`; `CategoriaService` usa `ChamadoRepository` (para listar chamados e impedir a exclusão de categoria em uso) e o método estático `ChamadoService.toResponseDTO`.
- **Conversão entidade/DTO** é manual, dentro dos services. DTOs são `record`s. Nos DTOs de PATCH, campo `null` significa "não alterar".
- **Mudança de status** passa por `ChamadoService.aplicarStatus`, que preenche `dataFechamento` só na transição para `FECHADO`. Há dois caminhos até ele: `PATCH /api/chamado/{id}/status` e `PATCH /api/chamado/{id}`. No segundo, o status chega como `String` e a categoria é buscada pelo nome, não pelo id.
- **Erros** são tratados em `exception/GlobalExceptionHandler`: exceções de domínio viram `ProblemDetail`; validação e erros genéricos usam `ErroResponseDTO`. Toda exceção sem handler próprio vira 500 "Erro interno inesperado". Ao criar uma exceção de domínio, adicione o handler.
- **Segurança** é stateless: só `POST /api/auth/login` e `/register` são públicos; o resto exige `Authorization: Bearer <token>`. `SecurityFilter` valida o token com `TokenService` e recarrega o `Usuario` do banco (a entidade implementa `UserDetails`). O token dura 2 horas, fixas no código: `jwt.expiration-minutes` é lida, mas não tem efeito. O registro sempre cria usuário `USER`.
- **Esquema do banco** é gerado pelo Hibernate (`ddl-auto: update`); não há migrations.
- **`Tecnico`** é só uma entidade; a relação de `Chamado` com técnico e usuário está comentada.

`TESTES-techdesk-chamados-api/bin/` é saída de IDE que foi versionada (tem cópias de `pom.xml` e `application.yaml`). Edite sempre os arquivos em `src/` e o `pom.xml` do módulo.

## Testes

Os testes de service usam `MockitoExtension`, `@Mock` nos repositories, `@InjectMocks` no service e AssertJ, sem contexto Spring. `AuthControllerTest` usa `@WebMvcTest` com a configuração de segurança real e o `UsuarioRepository` simulado; siga esse modelo para testar status HTTP e o `GlobalExceptionHandler`. Todos seguem o padrão `deveFazerAlgo` / `naoDeveFazerAlgo`, com `@DisplayName` em português.
