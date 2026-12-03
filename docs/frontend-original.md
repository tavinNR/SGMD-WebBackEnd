[frontend-original.md](https://github.com/user-attachments/files/35819688/frontend-original.md)
# SGMD

Front-end estático em HTML e CSS com as telas do wireframe. Abra `index.html` no navegador ou sirva a pasta com `python3 -m http.server 8080` a partir deste diretório.

## Telas

| Arquivo | Tela |
| --- | --- |
| `index.html` e `recuperar.html` | Login e instruções para recuperar senha |
| `inicio.html` | Dashboard |
| `usuario.html` e `editar.html` | Perfil e edição de dados |
| `catalogo.html` e `estoque.html` | Catálogo e alertas de estoque |
| `solicitacao.html`, `solicitacao-enviada.html` e `acompanhar.html` | Pedido, confirmação e acompanhamento |
| `relatorios.html` | Filtros, prévia e PDF de exemplo |
| `sobre.html` | Informações do sistema |

## Integração com Spring e Thymeleaf

Copie os arquivos HTML para `src/main/resources/templates/` e os estilos e ícones para `src/main/resources/static/`, preservando a pasta `vendor`. Use os controllers do projeto para servir as páginas e aplique `th:href` aos links com as rotas reais. A marcação pode ser dividida em fragmentos Thymeleaf para compartilhar o menu e o cabeçalho.

| Fluxo | Ligação com o backend |
| --- | --- |
| Login e saída | Conecte o formulário de login ao mecanismo de autenticação. Troque Entrar por um botão de envio e Sair pelo mecanismo de logout configurado. |
| Perfil | Preencha os dados do usuário autenticado. Configure a ação e os campos do formulário de edição conforme o DTO do projeto. |
| Dashboard, catálogo e estoque | Carregue avisos, calendário, entregas e materiais pelo model. Conecte os filtros ao controller e renderize as listas com `th:each`. |
| Solicitação | Carregue professores, setores e materiais. Vincule a seleção, a lista de itens e a observação ao DTO. Implemente adicionar, remover e enviar com o fluxo do projeto. Retorne o protocolo criado e mostre o histórico da solicitação. |
| Relatórios | Vincule tipo, mês, categoria e seções aos filtros. Renderize a prévia a partir dos dados consultados e aponte Gerar PDF para a rota de exportação. |
| Recuperação de senha | Configure o e-mail e o telefone reais do suporte. |

Os links de entrar, salvar e enviar permitem navegar pelo protótipo. A autenticação, a persistência, os filtros, a edição da lista de itens e a geração dinâmica de PDF dependem da integração. Os dados e o PDF do protótipo são exemplos.
