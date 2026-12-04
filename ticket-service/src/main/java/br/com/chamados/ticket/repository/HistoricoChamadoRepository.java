package br.com.chamados.ticket.repository;

import br.com.chamados.ticket.domain.HistoricoChamado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoricoChamadoRepository extends JpaRepository<HistoricoChamado, Long> {
    List<HistoricoChamado> findByChamadoIdOrderByIdAsc(Long chamadoId);
}
