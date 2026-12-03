# SGMD — Guia de Uso Passo a Passo

**Sistema de Gestão de Materiais Didáticos**

Este guia explica como instalar, executar e usar o SGMD do zero. Foi escrito para quem recebeu o arquivo `SGMD-projeto.zip`.

---

## 1. O que vem no pacote

```
SGMD-projeto.zip
├── GUIA-DE-USO.md          ← este guia
├── README.md               ← documentação técnica completa
├── pom.xml                 ← configuração do Maven
├── database/schema.sql     ← estrutura do banco (opcional)
├── docs/                   ← configurações de exemplo
├── scripts/smoke-test.ps1  ← teste automatizado
└── src/                    ← código-fonte (backend + front-end)
```

O sistema é uma aplicação **Java + Spring Boot** com front-end já integrado. Não é necessário instalar Node.js nem compilar o front-end.

---

## 2. O que precisa estar instalado

| Programa | Versão | Para que serve |
|---|---|---|
| Java (JDK) | 21 | Executar o sistema |
| Maven | 3.9 ou superior | Compilar o projeto |
| MySQL | 8 ou superior | Guardar os dados |

### 2.1 Conferir se já está instalado

Abra o **PowerShell** (menu Iniciar → digite `PowerShell`) e rode:

```powershell
java -version
mvn -version
mysql --version
```

- Se `java -version` mostrar `21`, está correto.
- Se algum comando não for reconhecido, instale o programa correspondente:
  - Java 21: <https://adoptium.net>
  - Maven: <https://maven.apache.org/download.cgi>
  - MySQL: <https://dev.mysql.com/downloads/installer/>

> **Dica:** ao instalar o Java e o Maven no Windows, marque a opção de adicionar ao `PATH`. Depois feche e abra o PowerShell novamente.

---

## 3. Passo 1 — Descompactar o projeto

1. Clique com o botão direito em `SGMD-projeto.zip`.
2. Escolha **Extrair tudo...**
3. Extraia para uma pasta simples, por exemplo:

```
C:\SGMD
```

Evite deixar dentro de `Downloads` ou em pastas com muitos caracteres especiais.

---

## 4. Passo 2 — Criar o banco de dados

1. Abra o **MySQL Command Line Client** ou o **MySQL Workbench**.
2. Entre com o usuário `root` e a senha que você definiu na instalação.
3. Execute:

```sql
CREATE DATABASE sgmd CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Pronto. As tabelas são criadas automaticamente na primeira execução do sistema.

> Se preferir, também é possível aplicar a estrutura pronta:
> ```powershell
> mysql -u root -p sgmd < database/schema.sql
> ```
> Mas isso **não é obrigatório**.

---

## 5. Passo 3 — Configurar a senha do banco

O sistema usa por padrão:

| Configuração | Valor padrão |
|---|---|
| Endereço | `localhost:3306` |
| Banco | `sgmd` |
| Usuário | `root` |
| Senha | vazia |

Se o seu MySQL **tem senha** (o mais comum), informe-a antes de iniciar. No PowerShell, dentro da pasta do projeto:

```powershell
cd C:\SGMD

$env:DB_URL="jdbc:mysql://localhost:3306/sgmd?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Cuiaba&characterEncoding=utf8"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="SUA_SENHA_AQUI"
```

Troque `SUA_SENHA_AQUI` pela senha real do MySQL.

> Essas variáveis valem apenas para a janela atual do PowerShell. Se fechar a janela, precisa configurar de novo.
>
> Alternativa permanente: edite `src/main/resources/application.yml` e preencha `password:` com a sua senha.

---

## 6. Passo 4 — Compilar e iniciar

Ainda no PowerShell, dentro da pasta do projeto:

```powershell
cd C:\SGMD
mvn clean package
```

A primeira compilação baixa dependências da internet e pode levar alguns minutos. Ao final deve aparecer `BUILD SUCCESS`.

Depois execute:

```powershell
java -jar target\sgmd.jar
```

Aguarde a mensagem:

```
Tomcat started on port 8080 (http)
Started SgmdApplication
```

**Não feche essa janela do PowerShell** enquanto estiver usando o sistema.

> Alternativa para desenvolver: `mvn spring-boot:run`
>
> Se recebeu também o arquivo `sgmd.jar`, pode pular a compilação e rodar direto:
> `java -jar sgmd.jar`

---

## 7. Passo 5 — Acessar o sistema

Abra o navegador e entre em:

**<http://localhost:8080>**

Na primeira execução, o sistema cria automaticamente usuários, categorias, materiais, estoque e solicitações de demonstração.

### Credenciais de demonstração

| Perfil | E-mail | Senha |
|---|---|---|
| Administrador | `admin@sgmd.edu.br` | `admin123` |
| Gestor | `gestor@sgmd.edu.br` | `gestor123` |
| Almoxarife | `almoxarife@sgmd.edu.br` | `almoxarife123` |
| Requisitante (professor) | `professor@sgmd.edu.br` | `professor123` |

Comece pelo **Administrador** para ver o sistema completo.

---

## 8. Conhecendo as telas

O menu lateral muda conforme o perfil do usuário.

### Dashboard (Início)
Mostra um resumo geral:
- quantidade de materiais cadastrados;
- itens em falta e abaixo do mínimo;
- solicitações aguardando análise;
- entregas registradas;
- avisos de estoque e movimentações recentes.

### Catálogo
Lista os materiais didáticos com busca e filtros.
- **Novo material:** cadastra nome, categoria, unidade, estoque mínimo e descrição.
- **Editar:** altera os dados do material.
- **Desativar:** impede novas solicitações (não apaga o histórico).

### Estoque
- **Saldos atuais:** quantidade disponível de cada material.
- **Alertas de reposição:** itens em falta ou abaixo do mínimo.
- **Registrar entrada:** adiciona quantidade, lote, origem e documento fiscal.
- **Registrar saída / perda:** retira quantidade com justificativa.
- **Movimentações recentes:** histórico de entradas e saídas.

> O estoque **nunca fica negativo**. O sistema bloqueia retiradas maiores que o saldo.

### Solicitação
Onde o requisitante monta o pedido:
1. escolhe os materiais e as quantidades;
2. informa turma e finalidade;
3. revisa os itens;
4. envia e recebe um **número de protocolo**.

### Acompanhar
Lista as solicitações e permite:
- **Gestor/Administrador:** aprovar ou rejeitar pedidos pendentes.
- **Almoxarife/Administrador:** registrar a entrega dos pedidos aprovados.
- **Requisitante:** acompanhar o status dos próprios pedidos.

### Relatórios
Gera relatórios com filtros de período e categoria:
- estoque atual;
- itens em falta;
- itens abaixo do mínimo;
- movimentações;
- consumo por material;
- consumo por turma;
- materiais mais utilizados.

O botão **Gerar PDF** baixa o relatório em PDF.

### Auditoria
Registro imutável de tudo que acontece: login, cadastros, aprovações, entregas e movimentações. Disponível para Administrador e Gestor.

### Usuários
O Administrador pode:
- listar usuários;
- criar novos usuários;
- ativar ou desativar acessos.

### Sobre nós
Informações sobre o sistema e sua finalidade.

---

## 9. Exercício completo: do pedido à entrega

Faça este roteiro para aprender o fluxo principal.

### Etapa 1 — Requisitante faz o pedido

1. Clique em **Sair**.
2. Entre com `professor@sgmd.edu.br` / `professor123`.
3. Abra **Solicitação**.
4. Escolha um material com saldo (ex.: papel A4) e informe a quantidade.
5. Preencha **turma** e **finalidade**.
6. Clique para enviar.
7. Anote o **protocolo** exibido.

### Etapa 2 — Gestor aprova

1. Clique em **Sair**.
2. Entre com `gestor@sgmd.edu.br` / `gestor123`.
3. Abra **Acompanhar**.
4. Localize o pedido pendente.
5. Clique em **Aprovar**.

> A aprovação **não baixa o estoque**. Ela apenas autoriza a entrega.

### Etapa 3 — Almoxarife entrega

1. Clique em **Sair**.
2. Entre com `almoxarife@sgmd.edu.br` / `almoxarife123`.
3. Abra **Acompanhar**.
4. No pedido aprovado, clique em **Entregar**.
5. Informe:
   - nome de quem recebeu;
   - CPF ou matrícula;
   - observação (opcional).
6. Confirme a entrega.

### Etapa 4 — Conferir o resultado

1. Entre como Administrador.
2. Abra **Estoque**: o saldo do material deve ter diminuído.
3. Abra **Acompanhar**: o pedido deve estar como **ENTREGUE**.
4. Abra **Auditoria**: veja o registro da aprovação e da entrega.

---

## 10. Como registrar entrada de estoque

1. Entre como **Administrador** ou **Almoxarife**.
2. Abra **Estoque**.
3. Em **Registrar entrada**, escolha o material.
4. Informe quantidade, lote, origem e documento fiscal (quando houver).
5. Clique em **Registrar entrada**.
6. Confira o novo saldo em **Saldos atuais**.

---

## 11. Como criar um usuário

1. Entre como **Administrador**.
2. Abra **Usuários**.
3. Preencha nome, e-mail, senha e perfil.
4. Salve.
5. O novo usuário já pode entrar com o e-mail e a senha cadastrados.

Perfis disponíveis:

| Perfil | Pode fazer |
|---|---|
| `ADMIN` | Tudo |
| `GESTOR` | Catálogo, aprovação, relatórios, auditoria e listagem de usuários |
| `ALMOXARIFE` | Catálogo, estoque, entregas e relatórios |
| `REQUISITANTE` | Consultar catálogo/estoque, criar e acompanhar as próprias solicitações |

---

## 12. Documentação da API (opcional)

Com o sistema rodando, acesse:

- Swagger UI: **<http://localhost:8080/swagger-ui/index.html>**
- OpenAPI JSON: **<http://localhost:8080/v3/api-docs>**

Lá é possível ver e testar todos os endpoints.

---

## 13. Rodar os testes (opcional)

```powershell
cd C:\SGMD
mvn test
```

Com o sistema já rodando, o teste de fumaça valida o fluxo completo:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1
```

> O teste de fumaça cria dados de teste no banco. Use apenas em ambiente de demonstração.

---

## 14. Como parar o sistema

Na janela do PowerShell onde o sistema está rodando, pressione:

```
Ctrl + C
```

Se aparecer a pergunta `Deseja finalizar o trabalho em lotes?`, digite `S` e pressione **Enter**.

---

## 15. Problemas comuns

### "Porta 8080 já está em uso"

Outro programa está usando a porta. Encerre-o ou rode o SGMD em outra porta:

```powershell
$env:SERVER_PORT="8081"
java -jar target\sgmd.jar
```

Depois acesse <http://localhost:8081>.

### "Access denied for user 'root'@'localhost'"

A senha do MySQL está incorreta ou não foi informada. Configure novamente:

```powershell
$env:DB_PASSWORD="sua_senha"
java -jar target\sgmd.jar
```

### "Unknown database 'sgmd'"

O banco não foi criado. Execute:

```sql
CREATE DATABASE sgmd CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### "java: command not found" ou "mvn não é reconhecido"

O Java ou o Maven não está no `PATH`. Reinstale marcando a opção de adicionar ao PATH e abra um novo PowerShell.

### A página abre, mas fica em branco ou dá erro

1. Confirme que o PowerShell mostra `Started SgmdApplication`.
2. Atualize a página com `Ctrl + F5`.
3. Verifique se você está em <http://localhost:8080> (e não em `https`).

### Quero começar do zero (apagar os dados de demonstração)

> **Atenção:** isto apaga todos os dados.

```sql
DROP DATABASE sgmd;
CREATE DATABASE sgmd CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Pare e inicie o sistema novamente. A carga inicial será recriada.

### Esqueci a senha de um usuário

Como Administrador, crie um novo usuário ou use a tela **Usuários** para ajustar o acesso. A recuperação de senha por e-mail é apenas informativa nesta versão.

---

## 16. Limitações desta versão (MVP acadêmico)

- Sessões ficam na memória do servidor (reiniciar exige novo login).
- CSRF está desabilitado para simplificar a integração.
- O banco é atualizado automaticamente pelo Hibernate (`ddl-auto=update`).
- Listagens não têm paginação.
- Cada solicitação permite uma única entrega.
- Não há anexos nem assinatura digital.
- A recuperação de senha não envia e-mail.

Para uso real, recomenda-se: HTTPS, CSRF habilitado, migrações versionadas (Flyway/Liquibase), banco com backup e senhas fortes.

---

## 17. Resumo rápido

```powershell
# 1. Criar o banco (no MySQL)
CREATE DATABASE sgmd CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

# 2. No PowerShell, dentro da pasta do projeto
cd C:\SGMD
$env:DB_PASSWORD="sua_senha"
mvn clean package
java -jar target\sgmd.jar

# 3. Abrir no navegador
http://localhost:8080

# 4. Entrar como administrador
admin@sgmd.edu.br / admin123
```

Pronto. O SGMD está funcionando.

---

**SGMD** — projeto acadêmico de gestão de materiais didáticos.
