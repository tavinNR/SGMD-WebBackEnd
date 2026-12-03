[README.md](https://github.com/user-attachments/files/35819900/README.md)
# SGMD — Sistema de Gestão de Materiais Didáticos

MVP acadêmico completo do SGMD: backend em **Java 21 + Spring Boot 3.3**, banco **MySQL 8**, autenticação por sessão e integração do front-end estático existente (HTML/CSS) com a API real.

O sistema controla catálogo de materiais, entradas e saídas de estoque, solicitações com fluxo de aprovação e entrega, distribuição com rastreabilidade, auditoria imutável e relatórios operacionais com exportação em PDF.

---

## Sumário

- [Visão geral](#visão-geral)
- [Requisitos atendidos](#requisitos-atendidos)
- [Tecnologias](#tecnologias)
- [Arquitetura](#arquitetura)
- [Como executar](#como-executar)
- [Credenciais de demonstração](#credenciais-de-demonstração)
- [Perfis e permissões](#perfis-e-permissões)
- [Endpoints da API](#endpoints-da-api)
- [Regras de negócio](#regras-de-negócio)
- [Relatórios](#relatórios)
- [Front-end](#front-end)
- [Testes](#testes)
- [Banco de dados](#banco-de-dados)
- [Segurança e LGPD](#segurança-e-lgpd)
- [Limitações conhecidas](#limitações-conhecidas)
- [Estrutura do projeto](#estrutura-do-projeto)

---

## Visão geral

O SGMD foi construído como um **monólito modular**, organizado por domínio:

```
br.edu.ifmt.sgmd
├── config        Security, OpenAPI, carga inicial
├── controller    Endpoints REST
├── domain        Entidades JPA e enums
├── dto           Requests e Responses (records)
├── exception     Exceções e tratamento centralizado
├── repository    Spring Data JPA
├── security      UserDetails, entry point e access denied
├── service       Regras de negócio e transações
└── util          Mascaramento de documentos
```

O front-end original foi preservado em identidade visual e estrutura. Foram feitos apenas ajustes incrementais: inclusão de `app.js`, estados de carregamento/erro/sucesso, telas de auditoria e usuários e adaptação dos formulários para a API.

## Requisitos atendidos

| Requisito | Implementação |
| --- | --- |
| RF01 — Autenticação e perfis | Login por e-mail/senha com BCrypt, sessão HTTP e quatro perfis (ADMIN, GESTOR, ALMOXARIFE, REQUISITANTE). |
| RF02 — Catálogo de materiais | CRUD de materiais e categorias, busca, filtros e situação de estoque. |
| RF03 — Controle de estoque | Entradas, saídas, perdas, lote, origem, documento fiscal e histórico de movimentações. |
| RF04 — Alertas de mínimo | Dashboard e telas de estoque com itens em falta e abaixo do mínimo. |
| RF05 — Solicitações | Criação com itens, protocolo, prevenção de duplicidade e ciclo PENDENTE → APROVADA/REJEITADA → ENTREGUE. |
| RF06 — Distribuição | Entrega com recebedor, documento, responsável, data/hora e baixa automática no estoque. |
| RF07 — Relatórios | Estoque, falta, abaixo do mínimo, movimentações, consumo, consumo por turma e mais utilizados, com PDF. |
| RNF — Auditoria e LGPD | Auditoria imutável de operações e mascaramento de CPF/documento nas respostas. |

## Tecnologias

- Java 21
- Spring Boot 3.3.5
- Spring Web, Spring Data JPA/Hibernate, Spring Security, Bean Validation
- MySQL 8.4
- Maven
- Lombok
- springdoc-openapi 2.6.0 (Swagger UI)
- OpenPDF 2.0.3
- Front-end HTML5 + CSS3 + JavaScript puro (sem framework)

## Arquitetura

- **Monólito modular** com separação Controller → Service → Repository → Entity.
- **DTOs** isolam a API das entidades JPA.
- **Transações** nos serviços de escrita; consultas marcadas como `readOnly`.
- **Lock pessimista** (`PESSIMISTIC_WRITE`) no estoque durante entradas, saídas e entregas, evitando saldo negativo em concorrência.
- **Sessão HTTP** (`JSESSIONID`) com Spring Security; CSRF desabilitado apenas para simplificar o MVP.
- **Auditoria** gravada na mesma transação das operações relevantes e sem endpoints de alteração/exclusão.

## Como executar

### Pré-requisitos

- JDK 21
- Maven 3.9+ (ou o Maven embutido na sua IDE)
- MySQL 8+

### 1. Criar o banco

```sql
CREATE DATABASE sgmd CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Opcionalmente, aplique o schema versionado:

```bash
mysql -u root -p sgmd < database/schema.sql
```

> O projeto usa `ddl-auto=update` por padrão no MVP. Para produção, use `validate` e gerencie o schema com migrações.

### 2. Configurar a conexão

As configurações aceitam variáveis de ambiente:

| Variável | Padrão |
| --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/sgmd?...` |
| `DB_USERNAME` | `root` |
| `DB_PASSWORD` | vazio |
| `SERVER_PORT` | `8080` |
| `SGMD_CARGA_INICIAL` | `true` |

Exemplo no PowerShell:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/sgmd?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Cuiaba&characterEncoding=utf8"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="sua_senha"
```

Também é possível usar `docs/application-example.yml` como referência e criar um `application-local.yml`.

### 3. Compilar e executar

```bash
mvn clean package
java -jar target/sgmd.jar
```

Ou em desenvolvimento:

```bash
mvn spring-boot:run
```

Acesse:

- Aplicação: <http://localhost:8080>
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

Na primeira execução, com banco vazio e `sgmd.carga-inicial=true`, são criados usuários, categorias, materiais, movimentações e solicitações de demonstração.

## Credenciais de demonstração

| Perfil | E-mail | Senha |
| --- | --- | --- |
| ADMIN | `admin@sgmd.edu.br` | `admin123` |
| GESTOR | `gestor@sgmd.edu.br` | `gestor123` |
| ALMOXARIFE | `almoxarife@sgmd.edu.br` | `almoxarife123` |
| REQUISITANTE | `professor@sgmd.edu.br` | `professor123` |

> Credenciais apenas para demonstração. Troque-as antes de qualquer uso real.

## Perfis e permissões

| Operação | ADMIN | GESTOR | ALMOXARIFE | REQUISITANTE |
| --- | :---: | :---: | :---: | :---: |
| Consultar catálogo/estoque | ✅ | ✅ | ✅ | ✅ |
| Gerenciar materiais/categorias | ✅ | ✅ | ✅ | — |
| Desativar materiais/categorias | ✅ | ✅ | — | — |
| Registrar entradas/saídas/perdas | ✅ | — | ✅ | — |
| Criar solicitação | ✅ | ✅ | — | ✅ |
| Aprovar/rejeitar solicitação | ✅ | ✅ | — | — |
| Registrar entrega | ✅ | — | ✅ | — |
| Relatórios e PDF | ✅ | ✅ | ✅ | — |
| Auditoria | ✅ | ✅ | — | — |
| Usuários (listar/criar/status) | ✅ | ✅ (listar) | — | — |

As permissões são verificadas **no servidor** com `@PreAuthorize`; o front-end apenas oculta ações não permitidas.

## Endpoints da API

### Autenticação

| Método | Rota | Descrição |
| --- | --- | --- |
| POST | `/api/auth/login` | Autentica e cria a sessão |
| POST | `/api/auth/logout` | Encerra a sessão |
| GET | `/api/auth/me` | Usuário autenticado |

### Usuários

| Método | Rota | Perfil |
| --- | --- | --- |
| GET | `/api/usuarios/me` | Autenticado |
| PUT | `/api/usuarios/me` | Autenticado |
| GET | `/api/usuarios` | ADMIN, GESTOR |
| GET | `/api/usuarios/requisitantes` | Autenticado |
| POST | `/api/usuarios` | ADMIN |
| PATCH | `/api/usuarios/{id}/status?ativo=true|false` | ADMIN |

### Categorias

| Método | Rota | Perfil |
| --- | --- | --- |
| GET | `/api/categorias` | Autenticado |
| POST | `/api/categorias` | ADMIN, GESTOR, ALMOXARIFE |
| PUT | `/api/categorias/{id}` | ADMIN, GESTOR, ALMOXARIFE |
| DELETE | `/api/categorias/{id}` | ADMIN, GESTOR |

### Materiais

| Método | Rota | Perfil |
| --- | --- | --- |
| GET | `/api/materiais?q=&categoriaId=&situacao=` | Autenticado |
| GET | `/api/materiais/{id}` | Autenticado |
| POST | `/api/materiais` | ADMIN, GESTOR, ALMOXARIFE |
| PUT | `/api/materiais/{id}` | ADMIN, GESTOR, ALMOXARIFE |
| DELETE | `/api/materiais/{id}` | ADMIN, GESTOR |

`situacao`: `OK`, `ABAIXO` ou `FALTA`.

### Estoque

| Método | Rota | Perfil |
| --- | --- | --- |
| GET | `/api/estoque?q=&categoriaId=&situacao=` | Autenticado |
| GET | `/api/estoque/movimentacoes` | ADMIN, GESTOR, ALMOXARIFE |
| POST | `/api/estoque/entradas` | ADMIN, ALMOXARIFE |
| POST | `/api/estoque/saidas` | ADMIN, ALMOXARIFE |
| POST | `/api/estoque/perdas` | ADMIN, ALMOXARIFE |

### Requisições

| Método | Rota | Perfil |
| --- | --- | --- |
| GET | `/api/requisicoes?status=` | Autenticado (requisitante vê apenas as próprias) |
| GET | `/api/requisicoes/{id}` | Autenticado (com a mesma restrição) |
| POST | `/api/requisicoes` | REQUISITANTE, ADMIN, GESTOR |
| POST | `/api/requisicoes/{id}/aprovar` | ADMIN, GESTOR |
| POST | `/api/requisicoes/{id}/rejeitar` | ADMIN, GESTOR |
| POST | `/api/requisicoes/{id}/distribuir` | ADMIN, ALMOXARIFE |

### Relatórios

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/api/relatorios/dashboard` | Indicadores, alertas, solicitações e movimentações recentes |
| GET | `/api/relatorios/estoque?categoriaId=` | Estoque atual |
| GET | `/api/relatorios/abaixo-minimo?categoriaId=` | Itens abaixo do mínimo |
| GET | `/api/relatorios/falta?categoriaId=` | Itens em falta |
| GET | `/api/relatorios/movimentacoes?inicio=&fim=&tipo=&categoriaId=` | Entradas, saídas e perdas por material |
| GET | `/api/relatorios/consumo?inicio=&fim=&categoriaId=` | Consumo (saídas) por material |
| GET | `/api/relatorios/consumo-turma?inicio=&fim=&categoriaId=` | Consumo por turma |
| GET | `/api/relatorios/mais-utilizados?inicio=&fim=&categoriaId=` | Top 10 materiais mais utilizados |
| GET | `/api/relatorios/pdf?tipo=&inicio=&fim=&categoriaId=` | Exportação em PDF |

`tipo` do PDF: `estoque`, `falta`, `abaixo-minimo`, `movimentacoes`, `consumo` ou `turmas`.

### Auditoria

| Método | Rota | Perfil |
| --- | --- | --- |
| GET | `/api/auditorias` | ADMIN, GESTOR |

> Não existem endpoints de atualização ou exclusão de auditoria.

## Regras de negócio

1. **Estoque nunca negativo**
   - Entradas somam; saídas, perdas e entregas subtraem.
   - O saldo é lido com lock pessimista antes de qualquer baixa.
   - Tentativas de baixa acima do saldo retornam `409 Conflict`.

2. **Aprovação não baixa estoque**
   - A aprovação apenas valida disponibilidade e muda o status para `APROVADA`.
   - O estoque é debitado somente no momento da **distribuição/entrega**.

3. **Ciclo da requisição**
   - `PENDENTE` → `APROVADA` → `ENTREGUE`
   - `PENDENTE` → `REJEITADA` (com motivo obrigatório)
   - Não é possível aprovar/rejeitar fora de `PENDENTE` nem entregar fora de `APROVADA`.

4. **Duplicidade**
   - Uma solicitação idêntica (mesmo solicitante, turma, finalidade e itens/quantidades) ainda `PENDENTE` é bloqueada.

5. **Disponibilidade**
   - Validada na criação, na aprovação e na entrega.
   - Materiais desativados não podem ser solicitados.

6. **Entrega parcial**
   - A distribuição aceita quantidades por item, limitadas ao solicitado.
   - Itens não entregues permanecem com `quantidadeEntregue = 0`.

7. **Rastreabilidade**
   - A entrega registra recebedor, documento, responsável, data/hora e observação.
   - Cada baixa gera uma `Movimentacao` com saldo anterior, saldo posterior, lote/origem quando aplicável e vínculo com o protocolo.

8. **Auditoria**
   - Operações de login, logout, criação, edição, aprovação, rejeição, entrega e movimentações são registradas com usuário, entidade, identificador, detalhes e data/hora.

## Relatórios

- **Estoque atual** — saldo, mínimo e situação por material.
- **Itens em falta** — saldo zero.
- **Itens abaixo do mínimo** — saldo positivo menor ou igual ao mínimo.
- **Movimentações** — entradas, saídas e perdas consolidadas por material no período.
- **Consumo por material** — somente saídas no período.
- **Consumo por turma** — quantidade consumida e número de requisições por turma.
- **Materiais mais utilizados** — top 10 por quantidade de saída.
- **PDF** — gerado no servidor com OpenPDF, respeitando os filtros.

Período padrão quando omitido: do primeiro dia do mês corrente até hoje.

## Front-end

O front-end original foi mantido em `src/main/resources/static`:

| Arquivo | Tela |
| --- | --- |
| `index.html` | Login |
| `recuperar.html` | Orientação de recuperação de senha |
| `inicio.html` | Dashboard |
| `usuario.html` / `editar.html` | Perfil e edição |
| `catalogo.html` | Catálogo e CRUD de materiais |
| `estoque.html` | Saldos, entradas, saídas/perdas, alertas e histórico |
| `solicitacao.html` | Montagem da solicitação |
| `solicitacao-enviada.html` | Confirmação com protocolo |
| `acompanhar.html` | Lista, detalhe, aprovação, rejeição e entrega |
| `relatorios.html` | Filtros, prévia e PDF |
| `auditoria.html` | Trilha de auditoria (ADMIN/GESTOR) |
| `usuarios.html` | Gestão de usuários (ADMIN) |
| `sobre.html` | Informações do sistema |

O arquivo `app.js` concentra a integração com a API, estados de carregamento, mensagens de erro/sucesso, permissões visuais e navegação por perfil.

O README original do protótipo foi preservado em `docs/frontend-original.md`.

## Testes

### Testes unitários

```bash
mvn test
```

Inclui testes de mascaramento de CPF/documento em `DocumentoUtilsTest`.

### Teste de fumaça automatizado

Com a aplicação em execução e a carga inicial habilitada:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/smoke-test.ps1
```

O script valida:

- login dos quatro perfis;
- dashboard e catálogo;
- criação de solicitação;
- bloqueio de aprovação e relatórios para REQUISITANTE;
- aprovação pelo GESTOR;
- bloqueio de movimentação de estoque para GESTOR;
- entrega pelo ALMOXARIFE com documento mascarado;
- bloqueio de saída acima do saldo;
- auditoria;
- consumo por turma;
- geração de PDF.

### Testes manuais sugeridos

1. Login com cada perfil e verificação do menu.
2. Cadastro/edição de material e tentativa de desativação com saldo.
3. Entrada de estoque e conferência do saldo.
4. Solicitação com item sem saldo (deve falhar).
5. Aprovação seguida de entrega parcial.
6. Geração dos relatórios e do PDF.
7. Consulta à auditoria após as operações.

## Banco de dados

O schema gerado pelo Hibernate foi exportado para `database/schema.sql` (estrutura, sem dados).

Entidades principais:

- `usuarios`
- `categorias`
- `materiais`
- `estoques`
- `movimentacoes`
- `requisicoes`
- `itens_requisicao`
- `distribuicoes`
- `auditorias`

Relações relevantes:

- `materiais.categoria_id → categorias.id`
- `estoques.material_id → materiais.id` (1:1)
- `movimentacoes.material_id → materiais.id`
- `movimentacoes.usuario_id → usuarios.id`
- `movimentacoes.requisicao_id → requisicoes.id` (opcional)
- `requisicoes.solicitante_id → usuarios.id`
- `itens_requisicao.requisicao_id → requisicoes.id`
- `itens_requisicao.material_id → materiais.id`
- `distribuicoes.requisicao_id → requisicoes.id` (1:1)
- `auditorias.usuario_id → usuarios.id` (opcional)

## Segurança e LGPD

- Senhas armazenadas com **BCrypt**.
- Autenticação por sessão HTTP; logout invalida a sessão.
- Autorização por perfil no servidor com `@PreAuthorize`.
- Requisitantes só consultam as próprias solicitações.
- CPF e documento do recebedor são **mascarados** nas respostas da API.
- Auditoria sem operações de alteração/remoção.
- Nenhuma senha real é versionada.
- Recomenda-se HTTPS, CSRF habilitado e gestão de segredos em produção.

## Limitações conhecidas

- Sessão em memória do servidor (não há cluster/Redis).
- CSRF desabilitado no MVP para simplificar a integração via `fetch`.
- `ddl-auto=update` em vez de migrações versionadas (Flyway/Liquibase).
- Recuperação de senha é apenas informativa; não envia e-mail.
- Listagens sem paginação (volume acadêmico).
- Entrega única por requisição, sem entregas complementares.
- Sem upload de anexos ou assinatura digital.
- Front-end em JavaScript puro, sem build/bundler.
- Datas e fuso configurados para `America/Cuiaba`.

## Estrutura do projeto

```
.
├── database/
│   └── schema.sql
├── docs/
│   ├── application-example.yml
│   └── frontend-original.md
├── scripts/
│   └── smoke-test.ps1
├── src/
│   ├── main/
│   │   ├── java/br/edu/ifmt/sgmd/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── domain/
│   │   │   ├── dto/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   ├── service/
│   │   │   ├── util/
│   │   │   └── SgmdApplication.java
│   │   └── resources/
│   │       ├── static/          # front-end integrado
│   │       └── application.yml
│   └── test/
├── pom.xml
└── README.md
```

---

**SGMD** — projeto acadêmico de gestão de materiais didáticos.
