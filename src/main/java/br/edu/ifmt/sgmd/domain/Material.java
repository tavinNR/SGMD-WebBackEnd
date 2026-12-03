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
@Table(name = "materiais", indexes = {
        @Index(name = "idx_material_codigo", columnList = "codigo", unique = true),
        @Index(name = "idx_material_nome", columnList = "nome")
})
public class Material {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(length = 500)
    private String descricao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(nullable = false, length = 30)
    private String unidadeMedida;

    @Column(nullable = false)
    private Integer estoqueMinimo = 0;

    @Column(nullable = false)
    private boolean ativo = true;

    @OneToOne(mappedBy = "material", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Estoque estoque;

    @Column(nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    public void vincularEstoque(Estoque estoque) {
        this.estoque = estoque;
        estoque.setMaterial(this);
    }

    @PrePersist
    void prePersist() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now();
        }
    }
}
