package br.com.chamados.financeiro.service;

import br.com.chamados.financeiro.domain.ChamadoFinanceiro;
import br.com.chamados.financeiro.exception.RecursoNaoEncontradoException;
import br.com.chamados.financeiro.messaging.ChamadoMensagem;
import br.com.chamados.financeiro.repository.ChamadoFinanceiroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChamadoFinanceiroServiceTest {
    @Mock
    private ChamadoFinanceiroRepository repository;

    private ChamadoFinanceiroService service;

    @BeforeEach
    void setUp() {
        service = new ChamadoFinanceiroService(repository);
    }

    @Test
    void registraChamadoNovo() {
        when(repository.existsById(1L)).thenReturn(false);

        boolean registrou = service.registrar(new ChamadoMensagem(1L, "Ana", "Fatura em aberto"));

        assertThat(registrou).isTrue();
        verify(repository).save(any(ChamadoFinanceiro.class));
    }

    @Test
    void ignoraMensagemDeChamadoJaRegistrado() {
        when(repository.existsById(1L)).thenReturn(true);

        boolean registrou = service.registrar(new ChamadoMensagem(1L, "Ana", "Fatura em aberto"));

        assertThat(registrou).isFalse();
        verify(repository, never()).save(any());
    }

    @Test
    void buscarInexistenteLancaNaoEncontrado() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar(9L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
