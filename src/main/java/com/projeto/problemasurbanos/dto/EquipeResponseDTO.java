package com.projeto.problemasurbanos.dto;

import com.projeto.problemasurbanos.entity.Equipe;

import java.util.Set;
import java.util.TreeSet;

public class EquipeResponseDTO {

    private final Long id;
    private final String nome;
    private final String descricao;
    private final Set<String> especialidades;
    private final boolean ativa;
    private final long funcionariosAtivos;
    private final long solicitacoesEmAberto;

    public EquipeResponseDTO(Equipe equipe, long funcionariosAtivos, long solicitacoesEmAberto) {
        this.id = equipe.getId();
        this.nome = equipe.getNome();
        this.descricao = equipe.getDescricao();
        this.especialidades = new TreeSet<>(equipe.getEspecialidades());
        this.ativa = equipe.isAtiva();
        this.funcionariosAtivos = funcionariosAtivos;
        this.solicitacoesEmAberto = solicitacoesEmAberto;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getDescricao() { return descricao; }
    public Set<String> getEspecialidades() { return especialidades; }
    public boolean isAtiva() { return ativa; }
    public long getFuncionariosAtivos() { return funcionariosAtivos; }
    public long getSolicitacoesEmAberto() { return solicitacoesEmAberto; }
}
