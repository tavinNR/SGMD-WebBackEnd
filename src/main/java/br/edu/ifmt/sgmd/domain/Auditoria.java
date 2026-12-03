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
@Table(name = "auditorias", indexes = {
        @Index(name = "idx_auditoria_data", columnList = "dataHora"),
        @Index(name = "idx_auditoria_entidade", columnList = "entidade"),
        @Index(name = "idx_auditoria_usuario", columnList = "usuario_id")
})
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false, updatable = false, length = 40)
    private String operacao;

    @Column(nullable = false, updatable = false, length = 60)
    private String entidade;

    @Column(updatable = false)
    private Long entidadeId;

    @Column(updatable = false, length = 1000)
    private String detalhes;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dataHora;

    @PrePersist
    void prePersist() {
        if (dataHora == null) {
            dataHora = LocalDateTime.now();
        }
    }
}
