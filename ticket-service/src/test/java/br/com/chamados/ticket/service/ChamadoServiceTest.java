package br.com.chamados.ticket.service;

import br.com.chamados.ticket.domain.Categoria;
import br.com.chamados.ticket.domain.Chamado;
import br.com.chamados.ticket.domain.StatusChamado;
import br.com.chamados.ticket.exception.ConflitoException;
import br.com.chamados.ticket.exception.RecursoNaoEncontradoException;
import br.com.chamados.ticket.messaging.ChamadoMensagem;
import br.com.chamados.ticket.messaging.FalhaPublicacaoException;
import br.com.chamados.ticket.messaging.PublicadorChamados;
import br.com.chamados.ticket.repository.ChamadoRepository;
import br.com.chamados.ticket.repository.HistoricoChamadoRepository;
import br.com.chamados.ticket.web.AbrirChamadoRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChamadoServiceTest {
    @Mock
    private ChamadoRepository chamadoRepository;

    @Mock
    private HistoricoChamadoRepository historicoRepository;

    @Mock
    private PublicadorChamados publicador;

    private ChamadoService service;

    @BeforeEach
    void setUp() {
        service = new ChamadoService(chamadoRepository, historicoRepository, publicador);
    }

    @Test
    void abrirChamadoTecnicoPublicaNaCategoriaTecnicaComIdNomeEDescricao() {
        simularGravacaoComId(1L);

        Chamado chamado = service.abrir(requisicao(Categoria.TECNICO));

        assertThat(chamado.getId()).isEqualTo(1L);
        assertThat(chamado.getStatus()).isEqualTo(StatusChamado.ABERTO);
        verify(publicador).publicar(Categoria.TECNICO, new ChamadoMensagem(1L, "Ana", "Sem internet"));
        verify(historicoRepository, times(2)).save(any());
    }

    @Test
    void abrirChamadoFinanceiroPublicaNaCategoriaFinanceira() {
        simularGravacaoComId(2L);

        service.abrir(requisicao(Categoria.FINANCEIRO));

        verify(publicador).publicar(Categoria.FINANCEIRO, new ChamadoMensagem(2L, "Ana", "Sem internet"));
    }

    @Test
    void falhaNoKafkaInterrompeOProcessoEPropagaAExcecao() {
        simularGravacaoComId(3L);
        doThrow(new FalhaPublicacaoException("chamado-tecnico", new RuntimeException("fora do ar")))
                .when(publicador).publicar(any(), any());

        assertThatThrownBy(() -> service.abrir(requisicao(Categoria.TECNICO)))
                .isInstanceOf(FalhaPublicacaoException.class);

        verify(historicoRepository, times(1)).save(any());
    }

    @Test
    void buscarChamadoInexistenteLancaNaoEncontrado() {
        when(chamadoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar(99L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void naoFechaChamadoJaFechado() {
        Chamado chamado = new Chamado("Ana", "ana@email.com", "11999990000", Categoria.TECNICO, "Sem internet");
        chamado.setId(5L);
        chamado.setStatus(StatusChamado.FECHADO);
        when(chamadoRepository.findById(5L)).thenReturn(Optional.of(chamado));

        assertThatThrownBy(() -> service.fechar(5L)).isInstanceOf(ConflitoException.class);
        verify(chamadoRepository, never()).save(any());
    }

    private void simularGravacaoComId(Long id) {
        when(chamadoRepository.save(any(Chamado.class))).thenAnswer(invocacao -> {
            Chamado chamado = invocacao.getArgument(0);
            chamado.setId(id);
            return chamado;
        });
    }

    private AbrirChamadoRequest requisicao(Categoria categoria) {
        return new AbrirChamadoRequest("Ana", "ana@email.com", "11999990000", categoria, "Sem internet");
    }
}
