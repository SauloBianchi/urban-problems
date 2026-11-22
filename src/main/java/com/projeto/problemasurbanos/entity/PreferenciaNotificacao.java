package com.projeto.problemasurbanos.entity;

import jakarta.persistence.*;

// O que cada pessoa quer receber como notificacao. Sem registro = valores padrao (ocorrencias proximas desligadas).
@Entity
@Table(name = "preferencias_notificacao")
public class PreferenciaNotificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "pessoa_id", nullable = false, unique = true)
    private Pessoa pessoa;

    private boolean statusAtualizado = true;
    private boolean equipeAtribuida = true;
    private boolean observacaoPublica = true;
    private boolean concluida = true;

    // Aviso de ocorrencia nova perto de um ponto escolhido pela pessoa (opcional)
    private boolean ocorrenciaProxima = false;
    private double raioKm = 1.0;
    private Double latitudeBase;
    private Double longitudeBase;

    // Alem do aviso dentro do sistema, enviar tambem por e-mail
    private boolean porEmail = false;

    public Long getId() { return id; }
    public Pessoa getPessoa() { return pessoa; }
    public void setPessoa(Pessoa pessoa) { this.pessoa = pessoa; }
    public boolean isStatusAtualizado() { return statusAtualizado; }
    public void setStatusAtualizado(boolean v) { this.statusAtualizado = v; }
    public boolean isEquipeAtribuida() { return equipeAtribuida; }
    public void setEquipeAtribuida(boolean v) { this.equipeAtribuida = v; }
    public boolean isObservacaoPublica() { return observacaoPublica; }
    public void setObservacaoPublica(boolean v) { this.observacaoPublica = v; }
    public boolean isConcluida() { return concluida; }
    public void setConcluida(boolean v) { this.concluida = v; }
    public boolean isOcorrenciaProxima() { return ocorrenciaProxima; }
    public void setOcorrenciaProxima(boolean v) { this.ocorrenciaProxima = v; }
    public double getRaioKm() { return raioKm; }
    public void setRaioKm(double v) { this.raioKm = v; }
    public Double getLatitudeBase() { return latitudeBase; }
    public void setLatitudeBase(Double v) { this.latitudeBase = v; }
    public Double getLongitudeBase() { return longitudeBase; }
    public void setLongitudeBase(Double v) { this.longitudeBase = v; }
    public boolean isPorEmail() { return porEmail; }
    public void setPorEmail(boolean v) { this.porEmail = v; }
}
