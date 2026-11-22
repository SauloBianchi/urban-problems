package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.PreferenciaNotificacao;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

// Entrada e saida das preferencias de notificacao
public class PreferenciaNotificacaoDTO {

    private boolean statusAtualizado = true;
    private boolean equipeAtribuida = true;
    private boolean observacaoPublica = true;
    private boolean concluida = true;
    private boolean ocorrenciaProxima = false;

    @DecimalMin(value = "0.1", message = "O raio minimo e 0,1 km")
    @DecimalMax(value = "20.0", message = "O raio maximo e 20 km")
    private double raioKm = 1.0;

    @DecimalMin(value = "-90.0", message = "Latitude deve estar entre -90 e 90")
    @DecimalMax(value = "90.0", message = "Latitude deve estar entre -90 e 90")
    private Double latitudeBase;

    @DecimalMin(value = "-180.0", message = "Longitude deve estar entre -180 e 180")
    @DecimalMax(value = "180.0", message = "Longitude deve estar entre -180 e 180")
    private Double longitudeBase;

    private boolean porEmail = false;

    public PreferenciaNotificacaoDTO() { }

    public PreferenciaNotificacaoDTO(PreferenciaNotificacao p) {
        this.statusAtualizado = p.isStatusAtualizado();
        this.equipeAtribuida = p.isEquipeAtribuida();
        this.observacaoPublica = p.isObservacaoPublica();
        this.concluida = p.isConcluida();
        this.ocorrenciaProxima = p.isOcorrenciaProxima();
        this.raioKm = p.getRaioKm();
        this.latitudeBase = p.getLatitudeBase();
        this.longitudeBase = p.getLongitudeBase();
        this.porEmail = p.isPorEmail();
    }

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
