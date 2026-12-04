package br.com.chamados.ticket.repository;

import br.com.chamados.ticket.domain.Chamado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChamadoRepository extends JpaRepository<Chamado, Long> {
}
