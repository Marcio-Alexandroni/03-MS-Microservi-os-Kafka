package br.com.chamados.financeiro.repository;

import br.com.chamados.financeiro.domain.ChamadoFinanceiro;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChamadoFinanceiroRepository extends JpaRepository<ChamadoFinanceiro, Long> {
}
