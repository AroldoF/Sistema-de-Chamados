# API de Chamados do IFRN

API REST em Spring Boot, com PostgreSQL, JPA, DTOs convertidos por MapStruct, autenticação JWT e autorização por perfil. O banco é versionado com Flyway.

## Executar

Requer Docker e Docker Compose:

```bash
docker compose up --build
```

A API fica em `http://localhost:8080`. Para encerrar sem apagar os dados: `docker compose down`. Para apagar também o volume do banco: `docker compose down -v`.

O segredo JWT de desenvolvimento e a validade do token são configuráveis por `JWT_SECRET` e `JWT_EXPIRATION_MS` (padrão: 3.600.000 ms). Defina um segredo próprio em qualquer ambiente compartilhado.

## Autenticação

O usuário ADMIN criado no primeiro início tem estas credenciais:

- E-mail: `admin@ifrn.edu.br`
- Senha: `Admin@123`

As migrations também criam contas de demonstração para percorrer o fluxo:

| Perfil | E-mail | Senha | Setor |
| --- | --- | --- | --- |
| SOLICITANTE | `ana@ifrn.edu.br` | `Solicita@123` | — |
| TECNICO | `carla@ifrn.edu.br` | `Tecnica@123` | COTIC |

As senhas dessas contas de demonstração são garantidas pelo aplicativo na inicialização para manter este fluxo de apresentação reproduzível. Para usar credenciais próprias, cadastre outros usuários.

Registre um solicitante em `POST /auth/registrar` com `name`, `email`, `registration` e `password`. O registro sempre cria o perfil `SOLICITANTE`; não aceita perfil nem setor enviados pelo cliente. Faça login em `POST /auth/login` com e-mail e senha. Nas rotas protegidas, envie `Authorization: Bearer <token>`.

```http
POST /auth/login
Content-Type: application/json

{"email":"admin@ifrn.edu.br","password":"Admin@123"}
```

## Rotas e perfis

| Rota | Acesso |
| --- | --- |
| `POST /auth/registrar`, `POST /auth/login` | Público |
| `/setores/**`, `/categorias/**` (GET) | ADMIN, SOLICITANTE, TECNICO autenticados |
| `/setores/**`, `/categorias/**` (demais métodos) | ADMIN |
| `/usuarios/**` | ADMIN; cadastro/edição restritos a técnicos |
| `POST /chamados` | SOLICITANTE |
| `GET /chamados`, `GET /chamados/{id}` | ADMIN (todos), TECNICO (setor), SOLICITANTE (próprios) |
| `PATCH /chamados/{id}/assumir`, `PATCH /chamados/{id}/resolver` | TECNICO do setor; resolver exige ser o técnico atribuído |
| `POST /chamados/{id}/interacoes` | Solicitante dono ou técnico atribuído |
| `PATCH /chamados/{id}/cancelar` | Solicitante dono, enquanto aberto |
| `/swagger-ui/index.html`, `/v3/api-docs/**` | Público |

Respostas de autenticação e autorização usam JSON com status `401` e `403`. Os filtros aceitam paginação por `page`, `size` (máximo 50) e `sort`.

## Fluxo demonstrativo

1. Registre um solicitante e faça login como ADMIN.
2. Crie um técnico com `POST /usuarios` (inclua `name`, `email`, `registration`, `password`, `type: "TECNICO"` e `departmentId`).
3. Faça login como solicitante e crie chamado em `POST /chamados` com `title`, `description`, `location`, `priority` e `categoryId`.
4. Faça login como técnico do setor e execute `PATCH /chamados/{id}/assumir` sem corpo, adicione interação e resolva em `PATCH /chamados/{id}/resolver` com `{"solution":"..."}`.
5. Tente consultar, como outro solicitante, o chamado alheio para demonstrar o `403`.

Uma coleção HTTP editável com o fluxo de autenticação e chamados está em [`chamados.http`](chamados.http). A documentação OpenAPI fica no Swagger.

## Persistência

As migrations Flyway criam o esquema e dados iniciais em `src/main/resources/db/migration`. O Hibernate usa `ddl-auto=validate`; alterações de banco entram em uma migration nova.
