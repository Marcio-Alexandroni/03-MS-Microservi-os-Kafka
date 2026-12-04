package br.com.chamados.tecnico.service;

import br.com.chamados.tecnico.domain.ChamadoTecnico;
import br.com.chamados.tecnico.exception.RecursoNaoEncontradoException;
import br.com.chamados.tecnico.messaging.ChamadoMensagem;
import br.com.chamados.tecnico.repository.ChamadoTecnicoRepository;
import br.com.chamados.tecnico.web.AtualizarChamadoTecnicoRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChamadoTecnicoService {
    private static final Logger log = LoggerFactory.getLogger(ChamadoTecnicoService.class);

    private final ChamadoTecnicoRepository repository;

    public ChamadoTecnicoService(ChamadoTecnicoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public boolean registrar(ChamadoMensagem mensagem) {
        if (repository.existsById(mensagem.id())) {
            log.warn("Chamado tecnico {} ja registrado; mensagem duplicada ignorada", mensagem.id());
            return false;
        }
        repository.save(new ChamadoTecnico(mensagem.id(), mensagem.nomeCliente(), mensagem.descricao()));
        log.info("Chamado tecnico {} recebido e encaminhado para a equipe tecnica (simulacao)", mensagem.id());
        return true;
    }

    @Transactional(readOnly = true)
    public ChamadoTecnico buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chamado tecnico " + id + " nao encontrado"));
    }

    @Transactional(readOnly = true)
    public List<ChamadoTecnico> listar() {
        return repository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional
    public ChamadoTecnico atualizar(Long id, AtualizarChamadoTecnicoRequest request) {
        ChamadoTecnico chamado = buscar(id);
        chamado.atualizar(
                request.tipoConexao(),
                request.velocidadeContratada(),
                request.velocidadeInformada(),
                request.possuiSinal(),
                request.enderecoInstalacao(),
                request.necessitaVisita());
        return repository.save(chamado);
    }
}
