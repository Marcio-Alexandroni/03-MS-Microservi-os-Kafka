package br.com.chamados.ticket.web;

import br.com.chamados.ticket.domain.Chamado;
import br.com.chamados.ticket.domain.HistoricoChamado;
import br.com.chamados.ticket.service.ChamadoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/chamados")
public class ChamadoController {
    private final ChamadoService service;

    public ChamadoController(ChamadoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Chamado> abrir(@Valid @RequestBody AbrirChamadoRequest request) {
        Chamado chamado = service.abrir(request);
        return ResponseEntity.created(URI.create("/api/chamados/" + chamado.getId())).body(chamado);
    }

    @GetMapping("/{id}")
    public Chamado buscar(@PathVariable("id") Long id) {
        return service.buscar(id);
    }

    @GetMapping
    public List<Chamado> listar() {
        return service.listar();
    }

    @GetMapping("/{id}/historico")
    public List<HistoricoChamado> historico(@PathVariable("id") Long id) {
        return service.historico(id);
    }

    @PatchMapping("/{id}/fechar")
    public Chamado fechar(@PathVariable("id") Long id) {
        return service.fechar(id);
    }
}
