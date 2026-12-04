package br.com.chamados.tecnico.web;

import br.com.chamados.tecnico.domain.ChamadoTecnico;
import br.com.chamados.tecnico.service.ChamadoTecnicoService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/chamados/tecnico")
public class ChamadoTecnicoController {
    private final ChamadoTecnicoService service;

    public ChamadoTecnicoController(ChamadoTecnicoService service) {
        this.service = service;
    }

    @PutMapping("/{id}")
    public ChamadoTecnico atualizar(@PathVariable("id") Long id,
                                    @Valid @RequestBody AtualizarChamadoTecnicoRequest request) {
        return service.atualizar(id, request);
    }

    @GetMapping("/{id}")
    public ChamadoTecnico buscar(@PathVariable("id") Long id) {
        return service.buscar(id);
    }

    @GetMapping
    public List<ChamadoTecnico> listar() {
        return service.listar();
    }
}
