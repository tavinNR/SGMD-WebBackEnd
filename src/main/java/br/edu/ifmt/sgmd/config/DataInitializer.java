package br.edu.ifmt.sgmd.config;

import br.edu.ifmt.sgmd.domain.Categoria;
import br.edu.ifmt.sgmd.domain.Distribuicao;
import br.edu.ifmt.sgmd.domain.Estoque;
import br.edu.ifmt.sgmd.domain.ItemRequisicao;
import br.edu.ifmt.sgmd.domain.Material;
import br.edu.ifmt.sgmd.domain.Movimentacao;
import br.edu.ifmt.sgmd.domain.Perfil;
import br.edu.ifmt.sgmd.domain.Requisicao;
import br.edu.ifmt.sgmd.domain.StatusRequisicao;
import br.edu.ifmt.sgmd.domain.TipoMovimentacao;
import br.edu.ifmt.sgmd.domain.Usuario;
import br.edu.ifmt.sgmd.repository.CategoriaRepository;
import br.edu.ifmt.sgmd.repository.DistribuicaoRepository;
import br.edu.ifmt.sgmd.repository.EstoqueRepository;
import br.edu.ifmt.sgmd.repository.MaterialRepository;
import br.edu.ifmt.sgmd.repository.MovimentacaoRepository;
import br.edu.ifmt.sgmd.repository.RequisicaoRepository;
import br.edu.ifmt.sgmd.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final MaterialRepository materialRepository;
    private final EstoqueRepository estoqueRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final RequisicaoRepository requisicaoRepository;
    private final DistribuicaoRepository distribuicaoRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${sgmd.carga-inicial:true}")
    private boolean cargaInicial;

    public DataInitializer(UsuarioRepository usuarioRepository,
                           CategoriaRepository categoriaRepository,
                           MaterialRepository materialRepository,
                           EstoqueRepository estoqueRepository,
                           MovimentacaoRepository movimentacaoRepository,
                           RequisicaoRepository requisicaoRepository,
                           DistribuicaoRepository distribuicaoRepository,
                           PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.materialRepository = materialRepository;
        this.estoqueRepository = estoqueRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.requisicaoRepository = requisicaoRepository;
        this.distribuicaoRepository = distribuicaoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!cargaInicial || usuarioRepository.count() > 0) {
            return;
        }

        Usuario admin = criarUsuario("Administrador SGMD", "admin@sgmd.edu.br", "admin123",
                "11111111111", "2026000", "Administrador", Perfil.ADMIN);
        Usuario gestor = criarUsuario("Lívia de Andrade", "gestor@sgmd.edu.br", "gestor123",
                "22222222222", "2026001", "Diretora", Perfil.GESTOR);
        Usuario almoxarife = criarUsuario("Marcos Oliveira", "almoxarife@sgmd.edu.br", "almoxarife123",
                "33333333333", "2026002", "Almoxarife", Perfil.ALMOXARIFE);
        Usuario professor = criarUsuario("Ana Souza", "professor@sgmd.edu.br", "professor123",
                "44444444444", "2026010", "Professora", Perfil.REQUISITANTE);

        Map<String, Categoria> categorias = new LinkedHashMap<>();
        categorias.put("Papelaria", criarCategoria("Papelaria", "Papéis, cartolinas e insumos de sala de aula."));
        categorias.put("Escrita", criarCategoria("Escrita", "Canetas, lápis, marcadores e correlatos."));
        categorias.put("Arquivo", criarCategoria("Arquivo", "Pastas, fichários e organização documental."));
        categorias.put("Livros", criarCategoria("Livros", "Livros didáticos e acervo pedagógico."));
        categorias.put("Pedagógico", criarCategoria("Pedagógico", "Materiais de apoio a atividades pedagógicas."));

        Map<String, Material> materiais = new LinkedHashMap<>();
        materiais.put("001", criarMaterial("001", "Papel A4", "Resma de papel branco A4 com 500 folhas.",
                categorias.get("Papelaria"), "Resma", 10, "Prateleira A1", 24, admin));
        materiais.put("002", criarMaterial("002", "Marcador", "Marcador para quadro branco na cor azul.",
                categorias.get("Escrita"), "Unidade", 10, "Gaveta B2", 8, admin));
        materiais.put("003", criarMaterial("003", "Pasta", "Pasta catálogo com 20 plásticos.",
                categorias.get("Arquivo"), "Unidade", 5, "Estante C1", 3, admin));
        materiais.put("004", criarMaterial("004", "Lápis", "Lápis grafite número 2.",
                categorias.get("Escrita"), "Unidade", 20, "Gaveta B1", 40, admin));
        materiais.put("005", criarMaterial("005", "Livro Didático", "Livro didático de matemática do ensino médio.",
                categorias.get("Livros"), "Unidade", 5, "Estante D1", 12, admin));
        materiais.put("006", criarMaterial("006", "Cartolina", "Cartolina branca para atividades pedagógicas.",
                categorias.get("Pedagógico"), "Unidade", 10, "Prateleira A2", 0, admin));
        materiais.put("007", criarMaterial("007", "Cola Branca", "Cola branca escolar de 90g.",
                categorias.get("Pedagógico"), "Unidade", 8, "Armário E1", 6, admin));

        Requisicao pendente = novaRequisicao(professor, "3º Ano A",
                "Reposição de material para atividade avaliativa", null,
                StatusRequisicao.PENDENTE, LocalDateTime.now().minusHours(5));
        pendente.adicionarItem(novoItem(materiais.get("001"), 2));
        pendente.adicionarItem(novoItem(materiais.get("002"), 1));
        requisicaoRepository.save(pendente);

        Requisicao aprovada = novaRequisicao(professor, "2º Ano B",
                "Projeto de leitura do bimestre", "Entregar na biblioteca.",
                StatusRequisicao.APROVADA, LocalDateTime.now().minusDays(1));
        aprovada.adicionarItem(novoItem(materiais.get("005"), 1));
        aprovada.setAnalisadoEm(LocalDateTime.now().minusHours(20));
        aprovada.setAnalisadoPor(gestor);
        requisicaoRepository.save(aprovada);

        Requisicao entregue = novaRequisicao(professor, "1º Ano A",
                "Aula de artes e confecção de cartazes", null,
                StatusRequisicao.ENTREGUE, LocalDateTime.now().minusDays(3));
        ItemRequisicao itemPasta = novoItem(materiais.get("003"), 1);
        ItemRequisicao itemLapis = novoItem(materiais.get("004"), 3);
        entregue.adicionarItem(itemPasta);
        entregue.adicionarItem(itemLapis);
        entregue.setAnalisadoEm(LocalDateTime.now().minusDays(3).plusHours(1));
        entregue.setAnalisadoPor(gestor);
        requisicaoRepository.save(entregue);

        baixarParaEntrega(entregue, itemPasta, almoxarife);
        baixarParaEntrega(entregue, itemLapis, almoxarife);

        Distribuicao distribuicao = new Distribuicao();
        distribuicao.setRequisicao(entregue);
        distribuicao.setEntreguePor(almoxarife);
        distribuicao.setRecebedorNome("Ana Souza");
        distribuicao.setRecebedorDocumento("44444444444");
        distribuicao.setObservacao("Retirada no almoxarifado.");
        distribuicao.setDataHora(LocalDateTime.now().minusDays(2));
        distribuicaoRepository.save(distribuicao);
        requisicaoRepository.save(entregue);
    }

    private Usuario criarUsuario(String nome, String email, String senha, String cpf,
                                 String matricula, String cargo, Perfil perfil) {
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenha(passwordEncoder.encode(senha));
        usuario.setCpf(cpf);
        usuario.setMatricula(matricula);
        usuario.setCargo(cargo);
        usuario.setPerfil(perfil);
        usuario.setAtivo(true);
        return usuarioRepository.save(usuario);
    }

    private Categoria criarCategoria(String nome, String descricao) {
        Categoria categoria = new Categoria();
        categoria.setNome(nome);
        categoria.setDescricao(descricao);
        categoria.setAtivo(true);
        return categoriaRepository.save(categoria);
    }

    private Material criarMaterial(String codigo, String nome, String descricao, Categoria categoria,
                                   String unidade, int minimo, String local, int saldo, Usuario admin) {
        Material material = new Material();
        material.setCodigo(codigo);
        material.setNome(nome);
        material.setDescricao(descricao);
        material.setCategoria(categoria);
        material.setUnidadeMedida(unidade);
        material.setEstoqueMinimo(minimo);
        material.setAtivo(true);

        Estoque estoque = new Estoque();
        estoque.setQuantidadeAtual(saldo);
        estoque.setLocalArmazenamento(local);
        material.vincularEstoque(estoque);
        materialRepository.save(material);

        if (saldo > 0) {
            Movimentacao movimentacao = new Movimentacao();
            movimentacao.setMaterial(material);
            movimentacao.setUsuario(admin);
            movimentacao.setTipo(TipoMovimentacao.ENTRADA);
            movimentacao.setQuantidade(saldo);
            movimentacao.setSaldoAnterior(0);
            movimentacao.setSaldoPosterior(saldo);
            movimentacao.setLote("LOTE-INICIAL");
            movimentacao.setOrigem("Carga inicial de demonstração");
            movimentacao.setDocumentoFiscal("NF-DEMO-001");
            movimentacao.setObservacao("Saldo inicial cadastrado para apresentação do sistema.");
            movimentacao.setDataHora(LocalDateTime.now().minusDays(30));
            movimentacaoRepository.save(movimentacao);
        }
        return material;
    }

    private Requisicao novaRequisicao(Usuario solicitante, String turma, String finalidade,
                                      String observacao, StatusRequisicao status, LocalDateTime criadoEm) {
        Requisicao requisicao = new Requisicao();
        requisicao.setSolicitante(solicitante);
        requisicao.setTurmaDestino(turma);
        requisicao.setFinalidade(finalidade);
        requisicao.setObservacao(observacao);
        requisicao.setStatus(status);
        requisicao.setCriadoEm(criadoEm);
        requisicao.setProtocolo("SGMD-%d-%04d".formatted(criadoEm.getYear(),
                requisicaoRepository.count() + 1));
        return requisicao;
    }

    private ItemRequisicao novoItem(Material material, int quantidade) {
        ItemRequisicao item = new ItemRequisicao();
        item.setMaterial(material);
        item.setQuantidadeSolicitada(quantidade);
        item.setQuantidadeEntregue(0);
        return item;
    }

    private void baixarParaEntrega(Requisicao requisicao, ItemRequisicao item, Usuario almoxarife) {
        Estoque estoque = item.getMaterial().getEstoque();
        int anterior = estoque.getQuantidadeAtual();
        int posterior = anterior - item.getQuantidadeSolicitada();
        estoque.setQuantidadeAtual(posterior);
        estoqueRepository.save(estoque);

        Movimentacao movimentacao = new Movimentacao();
        movimentacao.setMaterial(item.getMaterial());
        movimentacao.setUsuario(almoxarife);
        movimentacao.setRequisicao(requisicao);
        movimentacao.setTipo(TipoMovimentacao.SAIDA);
        movimentacao.setQuantidade(item.getQuantidadeSolicitada());
        movimentacao.setSaldoAnterior(anterior);
        movimentacao.setSaldoPosterior(posterior);
        movimentacao.setObservacao("Baixa pela requisição " + requisicao.getProtocolo());
        movimentacao.setDataHora(LocalDateTime.now().minusDays(2));
        movimentacaoRepository.save(movimentacao);

        item.setQuantidadeEntregue(item.getQuantidadeSolicitada());
    }
}
