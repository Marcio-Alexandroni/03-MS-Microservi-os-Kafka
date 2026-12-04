package br.com.chamados.ticket.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CategoriaTest {
    @Test
    void tecnicoVaiParaAFilaChamadoTecnico() {
        assertThat(Categoria.TECNICO.getTopico()).isEqualTo("chamado-tecnico");
    }

    @Test
    void financeiroVaiParaAFilaChamadoFinanceiro() {
        assertThat(Categoria.FINANCEIRO.getTopico()).isEqualTo("chamado-financeiro");
    }

    @Test
    void existemSomenteAsDuasCategoriasDoEnunciado() {
        assertThat(Categoria.values()).containsExactly(Categoria.TECNICO, Categoria.FINANCEIRO);
    }

    @Test
    void novoChamadoNasceAbertoComDataDeAbertura() {
        Chamado chamado = new Chamado("Ana", "ana@email.com", "11999990000", Categoria.TECNICO, "Sem internet");

        assertThat(chamado.getStatus()).isEqualTo(StatusChamado.ABERTO);
        assertThat(chamado.getDataAbertura()).isNotNull();
    }
}
