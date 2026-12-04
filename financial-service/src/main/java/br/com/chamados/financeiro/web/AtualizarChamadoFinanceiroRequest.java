package br.com.chamados.financeiro.web;

import br.com.chamados.financeiro.domain.FormaPagamento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AtualizarChamadoFinanceiroRequest(
        @NotBlank(message = "numeroFatura e obrigatorio") String numeroFatura,
        @NotNull(message = "valorFatura e obrigatorio")
        @Positive(message = "valorFatura deve ser maior que zero") BigDecimal valorFatura,
        @NotNull(message = "dataVencimento e obrigatoria (formato AAAA-MM-DD)") LocalDate dataVencimento,
        LocalDate dataPagamento,
        FormaPagamento formaPagamento) {
}
