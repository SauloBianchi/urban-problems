package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

// Material ou recurso usado numa obra e/ou numa intervencao. O custo total NAO e gravado: e calculado
// (quantidade x custo unitario, arredondado a 2 casas), assim nunca fica diferente das suas partes.
@Entity
@Table(name = "usos_material")
public class UsoMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String material;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantidade;

    @Column(nullable = false, length = 20)
    private String unidade;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal custoUnitario;

    @Column(nullable = false)
    private LocalDate dataUtilizacao;

    // Ao menos um dos dois vinculos (obra ou intervencao) e exigido no service
    @ManyToOne
    @JoinColumn(name = "obra_id")
    private Obra obra;

    @ManyToOne
    @JoinColumn(name = "intervencao_id")
    private Intervencao intervencao;

    @ManyToOne
    @JoinColumn(name = "equipe_id")
    private Equipe equipe;

    @Column(length = 500)
    private String observacoes;

    @Column(length = 100)
    private String autor;

    @Column(nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    public static BigDecimal calcularTotal(BigDecimal quantidade, BigDecimal custoUnitario) {
        return quantidade.multiply(custoUnitario).setScale(2, RoundingMode.HALF_UP);
    }

    // Sem campo correspondente: o JPA usa acesso por campo (o @Id esta no campo), entao isto nao vira coluna
    public BigDecimal getCustoTotal() { return calcularTotal(quantidade, custoUnitario); }

    public Long getId() { return id; }
    public String getMaterial() { return material; }
    public void setMaterial(String material) { this.material = material; }
    public BigDecimal getQuantidade() { return quantidade; }
    public void setQuantidade(BigDecimal quantidade) { this.quantidade = quantidade; }
    public String getUnidade() { return unidade; }
    public void setUnidade(String unidade) { this.unidade = unidade; }
    public BigDecimal getCustoUnitario() { return custoUnitario; }
    public void setCustoUnitario(BigDecimal custoUnitario) { this.custoUnitario = custoUnitario; }
    public LocalDate getDataUtilizacao() { return dataUtilizacao; }
    public void setDataUtilizacao(LocalDate dataUtilizacao) { this.dataUtilizacao = dataUtilizacao; }
    public Obra getObra() { return obra; }
    public void setObra(Obra obra) { this.obra = obra; }
    public Intervencao getIntervencao() { return intervencao; }
    public void setIntervencao(Intervencao intervencao) { this.intervencao = intervencao; }
    public Equipe getEquipe() { return equipe; }
    public void setEquipe(Equipe equipe) { this.equipe = equipe; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}
