package br.com.chamados.financeiro.service;

import br.com.chamados.financeiro.domain.ChamadoFinanceiro;
import br.com.chamados.financeiro.exception.RecursoNaoEncontradoException;
import br.com.chamados.financeiro.messaging.ChamadoMensagem;
import br.com.chamados.financeiro.repository.ChamadoFinanceiroRepository;
import br.com.chamados.financeiro.web.AtualizarChamadoFinanceiroRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChamadoFinanceiroService {
    private static final Logger log = LoggerFactory.getLogger(ChamadoFinanceiroService.class);

    private final ChamadoFinanceiroRepository repository;

    public ChamadoFinanceiroService(ChamadoFinanceiroRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public boolean registrar(ChamadoMensagem mensagem) {
        if (repository.existsById(mensagem.id())) {
            log.warn("Chamado financeiro {} ja registrado; mensagem duplicada ignorada", mensagem.id());
            return false;
        }
        repository.save(new ChamadoFinanceiro(mensagem.id(), mensagem.nomeCliente(), mensagem.descricao()));
        log.info("Chamado financeiro {} recebido para tratamento", mensagem.id());
        return true;
    }

    @Transactional(readOnly = true)
    public ChamadoFinanceiro buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chamado financeiro " + id + " nao encontrado"));
    }

    @Transactional(readOnly = true)
    public List<ChamadoFinanceiro> listar() {
        return repository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional
    public ChamadoFinanceiro atualizar(Long id, AtualizarChamadoFinanceiroRequest request) {
        ChamadoFinanceiro chamado = buscar(id);
        chamado.atualizar(
                request.numeroFatura(),
                request.valorFatura(),
                request.dataVencimento(),
                request.dataPagamento(),
                request.formaPagamento());
        return repository.save(chamado);
    }
}
