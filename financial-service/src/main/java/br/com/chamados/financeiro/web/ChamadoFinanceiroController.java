package br.com.chamados.financeiro.web;

import br.com.chamados.financeiro.domain.ChamadoFinanceiro;
import br.com.chamados.financeiro.service.ChamadoFinanceiroService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/chamados/financeiro")
public class ChamadoFinanceiroController {
    private final ChamadoFinanceiroService service;

    public ChamadoFinanceiroController(ChamadoFinanceiroService service) {
        this.service = service;
    }

    @PutMapping("/{id}")
    public ChamadoFinanceiro atualizar(@PathVariable("id") Long id,
                                       @Valid @RequestBody AtualizarChamadoFinanceiroRequest request) {
        return service.atualizar(id, request);
    }

    @GetMapping("/{id}")
    public ChamadoFinanceiro buscar(@PathVariable("id") Long id) {
        return service.buscar(id);
    }

    @GetMapping
    public List<ChamadoFinanceiro> listar() {
        return service.listar();
    }
}
