package br.edu.ifmt.sgmd.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "requisicoes", indexes = {
        @Index(name = "idx_req_protocolo", columnList = "protocolo", unique = true),
        @Index(name = "idx_req_status", columnList = "status"),
        @Index(name = "idx_req_solicitante", columnList = "solicitante_id")
})
public class Requisicao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String protocolo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitante_id", nullable = false)
    private Usuario solicitante;

    @Column(nullable = false, length = 80)
    private String turmaDestino;

    @Column(nullable = false, length = 255)
    private String finalidade;

    @Column(length = 500)
    private String observacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusRequisicao status = StatusRequisicao.PENDENTE;

    @Column(nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    private LocalDateTime analisadoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analisado_por_id")
    private Usuario analisadoPor;

    @Column(length = 255)
    private String motivoRejeicao;

    @OneToMany(mappedBy = "requisicao", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemRequisicao> itens = new ArrayList<>();

    @OneToOne(mappedBy = "requisicao", fetch = FetchType.LAZY)
    private Distribuicao distribuicao;

    public void adicionarItem(ItemRequisicao item) {
        itens.add(item);
        item.setRequisicao(this);
    }

    @PrePersist
    void prePersist() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now();
        }
    }
}
