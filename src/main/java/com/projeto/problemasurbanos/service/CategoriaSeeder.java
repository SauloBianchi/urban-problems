package com.projeto.problemasurbanos.service;

import com.projeto.problemasurbanos.entity.Categoria;
import com.projeto.problemasurbanos.repository.CategoriaRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Na primeira execucao (tabela vazia) cria as 6 categorias originais do sistema. */
@Component
@Order(1)
public class CategoriaSeeder implements ApplicationRunner {

    private final CategoriaRepository categoriaRepository;

    public CategoriaSeeder(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (categoriaRepository.count() > 0) {
            return;
        }
        criar("BURACO", "Asfalto / Buraco", "construction");
        criar("ILUMINACAO", "Iluminação Pública", "lightbulb");
        criar("SEMAFORO", "Semáforo / Sinalização", "traffic");
        criar("DESCARTE_IRREGULAR", "Descarte Irregular", "delete");
        criar("QUEDA_ARVORE", "Queda de Árvore", "park");
        criar("ALAGAMENTO", "Alagamento / Bueiro", "water_drop");
    }

    private void criar(String codigo, String nome, String icone) {
        Categoria c = new Categoria();
        c.setCodigo(codigo);
        c.setNome(nome);
        c.setIcone(icone);
        categoriaRepository.save(c);
    }
}
