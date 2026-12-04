package br.com.chamados.tecnico.repository;

import br.com.chamados.tecnico.domain.ChamadoTecnico;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChamadoTecnicoRepository extends JpaRepository<ChamadoTecnico, Long> {
}
