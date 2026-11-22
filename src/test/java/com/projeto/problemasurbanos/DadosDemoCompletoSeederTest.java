package com.projeto.problemasurbanos;

import com.projeto.problemasurbanos.entity.Aviso;
import com.projeto.problemasurbanos.entity.AtividadeProgramada;
import com.projeto.problemasurbanos.entity.CategoriaEquipamento;
import com.projeto.problemasurbanos.entity.Conservacao;
import com.projeto.problemasurbanos.entity.Equipamento;
import com.projeto.problemasurbanos.entity.Fiscalizacao;
import com.projeto.problemasurbanos.entity.Infraestrutura;
import com.projeto.problemasurbanos.entity.Intervencao;
import com.projeto.problemasurbanos.entity.Obra;
import com.projeto.problemasurbanos.entity.ResultadoFiscalizacao;
import com.projeto.problemasurbanos.entity.SituacaoAtividade;
import com.projeto.problemasurbanos.entity.SituacaoAviso;
import com.projeto.problemasurbanos.entity.StatusObra;
import com.projeto.problemasurbanos.entity.TipoAtividade;
import com.projeto.problemasurbanos.entity.TipoInfraestrutura;
import com.projeto.problemasurbanos.entity.TipoIntervencao;
import com.projeto.problemasurbanos.entity.TipoIrregularidade;
import com.projeto.problemasurbanos.entity.UsoMaterial;
import com.projeto.problemasurbanos.repository.AtividadeProgramadaRepository;
import com.projeto.problemasurbanos.repository.FiscalizacaoRepository;
import com.projeto.problemasurbanos.repository.FuncionarioRepository;
import com.projeto.problemasurbanos.repository.InfraestruturaRepository;
import com.projeto.problemasurbanos.repository.IntervencaoRepository;
import com.projeto.problemasurbanos.repository.OcorrenciaDetalheRepository;
import com.projeto.problemasurbanos.repository.UsoMaterialRepository;
import com.projeto.problemasurbanos.service.DadosDemoCompletoSeeder;
import com.projeto.problemasurbanos.service.DadosDemoVolumeSeeder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O seed completo preenche todos os modulos, cobre todos os valores de cada enum, e e idempotente. Cada modulo e
 * independente: sem bairros, equipes e ocorrencias de base o seed nao quebra. O seed de volume (15 ocorrencias) roda
 * antes so para existirem bairros, equipes e ocorrencias para ligar.
 */
@TestPropertySource(properties = "app.seed.volume.ocorrencias=15")
class DadosDemoCompletoSeederTest extends TesteBase {

    @Autowired ApplicationContext contexto;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired AtividadeProgramadaRepository atividades;
    @Autowired InfraestruturaRepository infraestruturas;
    @Autowired IntervencaoRepository intervencoes;
    @Autowired FiscalizacaoRepository fiscalizacoes;
    @Autowired UsoMaterialRepository materiais;
    @Autowired OcorrenciaDetalheRepository detalhes;

    // Cria o seeder pelo Spring (injeta servicos, repositorios e @Value), ja que o seed fica desligado no perfil de teste
    private DadosDemoCompletoSeeder completo() {
        return contexto.getAutowireCapableBeanFactory().createBean(DadosDemoCompletoSeeder.class);
    }

    private void prepararBase() {
        contexto.getAutowireCapableBeanFactory().createBean(DadosDemoVolumeSeeder.class).popular();
    }

    @Test
    void preencheTodosOsModulosECobreTodosOsValores() {
        prepararBase();
        completo().popular();

        assertTrue(secretariaRepository.count() >= 7, "secretarias");
        assertTrue(funcionarios.count() >= 8, "funcionários");
        assertTrue(equipamentoRepository.count() >= 20, "equipamentos");
        assertTrue(obraRepository.count() >= 10, "obras");
        assertTrue(atividades.count() >= 18, "atividades");
        assertTrue(infraestruturas.count() >= 24, "infraestruturas");
        assertTrue(intervencoes.count() >= 24, "intervenções");
        assertTrue(fiscalizacoes.count() >= 14, "fiscalizações");
        assertTrue(materiais.count() >= 30, "materiais");
        assertTrue(detalhes.count() >= 10, "detalhes das ocorrências");
        assertTrue(arquivoRepository.count() >= 6, "documentos");

        Set<CategoriaEquipamento> categorias = equipamentoRepository.findAll().stream()
                .map(Equipamento::getCategoria).collect(Collectors.toSet());
        assertEquals(EnumSet.allOf(CategoriaEquipamento.class), categorias, "todas as categorias de equipamento");
        Set<Conservacao> estados = equipamentoRepository.findAll().stream()
                .map(Equipamento::getConservacao).collect(Collectors.toSet());
        assertEquals(EnumSet.allOf(Conservacao.class), estados, "todos os estados de conservação dos equipamentos");

        Set<StatusObra> statusObras = obraRepository.findAll().stream().map(Obra::getStatus).collect(Collectors.toSet());
        assertEquals(EnumSet.allOf(StatusObra.class), statusObras, "obras em todos os status");

        List<AtividadeProgramada> lista = atividades.findAll();
        assertEquals(EnumSet.allOf(SituacaoAtividade.class),
                lista.stream().map(AtividadeProgramada::getSituacao).collect(Collectors.toSet()), "todas as situações de atividade");
        assertEquals(EnumSet.allOf(TipoAtividade.class),
                lista.stream().map(AtividadeProgramada::getTipo).collect(Collectors.toSet()), "todos os tipos de atividade");

        assertEquals(EnumSet.allOf(TipoInfraestrutura.class),
                infraestruturas.findAll().stream().map(Infraestrutura::getTipo).collect(Collectors.toSet()), "todos os tipos de infraestrutura");
        assertEquals(EnumSet.allOf(Conservacao.class),
                infraestruturas.findAll().stream().map(Infraestrutura::getConservacao).collect(Collectors.toSet()), "todos os estados da infraestrutura");
        assertEquals(EnumSet.allOf(TipoIntervencao.class),
                intervencoes.findAll().stream().map(Intervencao::getTipo).collect(Collectors.toSet()), "todos os tipos de intervenção");

        assertEquals(EnumSet.allOf(TipoIrregularidade.class),
                fiscalizacoes.findAll().stream().map(Fiscalizacao::getTipo).collect(Collectors.toSet()), "todos os tipos de irregularidade");
        assertEquals(EnumSet.allOf(ResultadoFiscalizacao.class),
                fiscalizacoes.findAll().stream().map(Fiscalizacao::getResultado).collect(Collectors.toSet()), "todos os resultados de vistoria");

        // todo material liga a uma obra e/ou a uma intervenção
        for (UsoMaterial u : materiais.findAll()) {
            assertTrue(u.getObra() != null || u.getIntervencao() != null, "material sem obra nem intervenção");
        }

        // avisos nas três situações (rascunho, agendado, vigente, encerrado) e em todas as categorias
        LocalDate hoje = LocalDate.now();
        Set<SituacaoAviso> situacoes = avisoRepository.findAll().stream()
                .map(a -> a.getSituacao(hoje)).collect(Collectors.toSet());
        assertEquals(EnumSet.allOf(SituacaoAviso.class), situacoes, "avisos em todas as situações");
        Set<Object> categoriasAviso = new HashSet<>();
        for (Aviso a : avisoRepository.findAll()) {
            categoriasAviso.add(a.getCategoria());
        }
        assertTrue(categoriasAviso.size() >= 8, "avisos em todas as 8 categorias");
    }

    @Test
    void rodarDuasVezesNaoDuplica() {
        prepararBase();
        DadosDemoCompletoSeeder seeder = completo();
        seeder.popular();
        String antes = contagens();

        seeder.popular();
        assertEquals(antes, contagens(), "a segunda execução não deve criar nada");
    }

    @Test
    void semBairrosEquipesNemOcorrenciasNaoQuebra() {
        // sem seed de base: nenhum bairro, equipe ou ocorrência para ligar; cada módulo segue por conta própria
        assertDoesNotThrow(() -> completo().popular());

        assertTrue(secretariaRepository.count() >= 7);
        assertTrue(equipamentoRepository.count() >= 20);
        assertTrue(obraRepository.count() >= 10);
        assertTrue(atividades.count() >= 18);
        assertTrue(infraestruturas.count() >= 24);
        assertEquals(0, funcionarios.count(), "sem equipes não há como vincular funcionários");
        assertEquals(0, detalhes.count(), "sem ocorrências não há detalhes");
    }

    @Test
    void desligadoNaoCriaNada() {
        DadosDemoCompletoSeeder seeder = completo();
        ReflectionTestUtils.setField(seeder, "completo", false);
        seeder.popular();

        assertEquals(0, secretariaRepository.count());
        assertEquals(0, obraRepository.count());
        assertEquals(0, equipamentoRepository.count());
    }

    private String contagens() {
        return secretariaRepository.count() + "/" + funcionarios.count() + "/" + equipamentoRepository.count() + "/"
                + obraRepository.count() + "/" + atividades.count() + "/" + infraestruturas.count() + "/"
                + intervencoes.count() + "/" + fiscalizacoes.count() + "/" + materiais.count() + "/"
                + detalhes.count() + "/" + avisoRepository.count() + "/" + arquivoRepository.count();
    }
}
