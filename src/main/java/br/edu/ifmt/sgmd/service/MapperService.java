package br.edu.ifmt.sgmd.service;

import br.edu.ifmt.sgmd.domain.Auditoria;
import br.edu.ifmt.sgmd.domain.Categoria;
import br.edu.ifmt.sgmd.domain.Distribuicao;
import br.edu.ifmt.sgmd.domain.Estoque;
import br.edu.ifmt.sgmd.domain.ItemRequisicao;
import br.edu.ifmt.sgmd.domain.Material;
import br.edu.ifmt.sgmd.domain.Movimentacao;
import br.edu.ifmt.sgmd.domain.Requisicao;
import br.edu.ifmt.sgmd.domain.Usuario;
import br.edu.ifmt.sgmd.dto.AuditoriaResponse;
import br.edu.ifmt.sgmd.dto.CategoriaResponse;
import br.edu.ifmt.sgmd.dto.MaterialResponse;
import br.edu.ifmt.sgmd.dto.MovimentacaoResponse;
import br.edu.ifmt.sgmd.dto.RequisicaoResponse;
import br.edu.ifmt.sgmd.dto.UsuarioResponse;
import br.edu.ifmt.sgmd.util.DocumentoUtils;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MapperService {

    public UsuarioResponse usuario(Usuario usuario, boolean mascararCpf) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                mascararCpf ? DocumentoUtils.mascararCpf(usuario.getCpf()) : usuario.getCpf(),
                usuario.getMatricula(),
                usuario.getCargo(),
                usuario.getPerfil(),
                usuario.getEscola(),
                usuario.isAtivo()
        );
    }

    public CategoriaResponse categoria(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome(),
                categoria.getDescricao(), categoria.isAtivo());
    }

    public MaterialResponse material(Material material) {
        int saldo = saldo(material);
        String situacao = saldo == 0 ? "FALTA" : saldo <= material.getEstoqueMinimo() ? "ABAIXO" : "OK";
        Estoque estoque = material.getEstoque();
        return new MaterialResponse(
                material.getId(),
                material.getCodigo(),
                material.getNome(),
                material.getDescricao(),
                material.getCategoria().getId(),
                material.getCategoria().getNome(),
                material.getUnidadeMedida(),
                material.getEstoqueMinimo(),
                saldo,
                estoque != null ? estoque.getLocalArmazenamento() : null,
                situacao,
                material.isAtivo()
        );
    }

    public MovimentacaoResponse movimentacao(Movimentacao movimentacao) {
        return new MovimentacaoResponse(
                movimentacao.getId(),
                movimentacao.getTipo(),
                movimentacao.getMaterial().getId(),
                movimentacao.getMaterial().getCodigo(),
                movimentacao.getMaterial().getNome(),
                movimentacao.getMaterial().getUnidadeMedida(),
                movimentacao.getQuantidade(),
                movimentacao.getSaldoAnterior(),
                movimentacao.getSaldoPosterior(),
                movimentacao.getLote(),
                movimentacao.getOrigem(),
                movimentacao.getDocumentoFiscal(),
                movimentacao.getObservacao(),
                movimentacao.getDataHora(),
                movimentacao.getUsuario().getNome(),
                movimentacao.getRequisicao() != null ? movimentacao.getRequisicao().getProtocolo() : null
        );
    }

    public RequisicaoResponse requisicao(Requisicao requisicao) {
        List<RequisicaoResponse.ItemResponse> itens = requisicao.getItens().stream()
                .map(this::item)
                .toList();

        Distribuicao distribuicao = requisicao.getDistribuicao();
        RequisicaoResponse.DistribuicaoResponse distribuicaoResponse = distribuicao == null ? null
                : new RequisicaoResponse.DistribuicaoResponse(
                        distribuicao.getId(),
                        distribuicao.getRecebedorNome(),
                        DocumentoUtils.mascararDocumento(distribuicao.getRecebedorDocumento()),
                        distribuicao.getEntreguePor().getNome(),
                        distribuicao.getDataHora(),
                        distribuicao.getObservacao()
                );

        int totalUnidades = requisicao.getItens().stream()
                .mapToInt(ItemRequisicao::getQuantidadeSolicitada)
                .sum();

        return new RequisicaoResponse(
                requisicao.getId(),
                requisicao.getProtocolo(),
                requisicao.getSolicitante().getId(),
                requisicao.getSolicitante().getNome(),
                requisicao.getTurmaDestino(),
                requisicao.getFinalidade(),
                requisicao.getObservacao(),
                requisicao.getStatus(),
                requisicao.getCriadoEm(),
                requisicao.getAnalisadoEm(),
                requisicao.getAnalisadoPor() != null ? requisicao.getAnalisadoPor().getNome() : null,
                requisicao.getMotivoRejeicao(),
                itens,
                distribuicaoResponse,
                totalUnidades
        );
    }

    public AuditoriaResponse auditoria(Auditoria auditoria) {
        return new AuditoriaResponse(
                auditoria.getId(),
                auditoria.getUsuario() != null ? auditoria.getUsuario().getNome() : "Sistema",
                auditoria.getOperacao(),
                auditoria.getEntidade(),
                auditoria.getEntidadeId(),
                auditoria.getDetalhes(),
                auditoria.getDataHora()
        );
    }

    private RequisicaoResponse.ItemResponse item(ItemRequisicao item) {
        return new RequisicaoResponse.ItemResponse(
                item.getId(),
                item.getMaterial().getId(),
                item.getMaterial().getCodigo(),
                item.getMaterial().getNome(),
                item.getMaterial().getUnidadeMedida(),
                item.getQuantidadeSolicitada(),
                item.getQuantidadeEntregue()
        );
    }

    private int saldo(Material material) {
        return material.getEstoque() != null ? material.getEstoque().getQuantidadeAtual() : 0;
    }
}
