package br.com.chamados.ticket.service;

import br.com.chamados.ticket.domain.Chamado;
import br.com.chamados.ticket.domain.HistoricoChamado;
import br.com.chamados.ticket.domain.StatusChamado;
import br.com.chamados.ticket.exception.ConflitoException;
import br.com.chamados.ticket.exception.RecursoNaoEncontradoException;
import br.com.chamados.ticket.messaging.ChamadoMensagem;
import br.com.chamados.ticket.messaging.PublicadorChamados;
import br.com.chamados.ticket.repository.ChamadoRepository;
import br.com.chamados.ticket.repository.HistoricoChamadoRepository;
import br.com.chamados.ticket.web.AbrirChamadoRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChamadoService {
    private final ChamadoRepository chamadoRepository;
    private final HistoricoChamadoRepository historicoRepository;
    private final PublicadorChamados publicador;

    public ChamadoService(ChamadoRepository chamadoRepository,
                          HistoricoChamadoRepository historicoRepository,
                          PublicadorChamados publicador) {
        this.chamadoRepository = chamadoRepository;
        this.historicoRepository = historicoRepository;
        this.publicador = publicador;
    }

    @Transactional
    public Chamado abrir(AbrirChamadoRequest request) {
        Chamado chamado = chamadoRepository.save(new Chamado(
                request.nomeCliente(),
                request.email(),
                request.telefone(),
                request.categoria(),
                request.descricao()));

        registrarHistorico(chamado, "Chamado aberto");

        publicador.publicar(chamado.getCategoria(),
                new ChamadoMensagem(chamado.getId(), chamado.getNomeCliente(), chamado.getDescricao()));

        registrarHistorico(chamado, "Chamado encaminhado para a fila " + chamado.getCategoria().getTopico());
        return chamado;
    }

    @Transactional(readOnly = true)
    public Chamado buscar(Long id) {
        return chamadoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chamado " + id + " nao encontrado"));
    }

    @Transactional(readOnly = true)
    public List<Chamado> listar() {
        return chamadoRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional(readOnly = true)
    public List<HistoricoChamado> historico(Long id) {
        buscar(id);
        return historicoRepository.findByChamadoIdOrderByIdAsc(id);
    }

    @Transactional
    public Chamado fechar(Long id) {
        Chamado chamado = buscar(id);
        if (chamado.getStatus() == StatusChamado.FECHADO) {
            throw new ConflitoException("Chamado " + id + " ja esta FECHADO");
        }
        chamado.setStatus(StatusChamado.FECHADO);
        Chamado salvo = chamadoRepository.save(chamado);
        registrarHistorico(salvo, "Chamado fechado");
        return salvo;
    }

    private void registrarHistorico(Chamado chamado, String evento) {
        historicoRepository.save(new HistoricoChamado(chamado.getId(), chamado.getStatus(), evento));
    }
}
