package br.edu.ifmt.sgmd.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "movimentacoes", indexes = {
        @Index(name = "idx_mov_data", columnList = "dataHora"),
        @Index(name = "idx_mov_material", columnList = "material_id"),
        @Index(name = "idx_mov_requisicao", columnList = "requisicao_id")
})
public class Movimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimentacao tipo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private Material material;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requisicao_id")
    private Requisicao requisicao;

    @Column(nullable = false)
    private Integer quantidade;

    @Column(nullable = false)
    private Integer saldoAnterior;

    @Column(nullable = false)
    private Integer saldoPosterior;

    @Column(length = 60)
    private String lote;

    @Column(length = 160)
    private String origem;

    @Column(length = 80)
    private String documentoFiscal;

    @Column(length = 500)
    private String observacao;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dataHora;

    @PrePersist
    void prePersist() {
        if (dataHora == null) {
            dataHora = LocalDateTime.now();
        }
    }
}
