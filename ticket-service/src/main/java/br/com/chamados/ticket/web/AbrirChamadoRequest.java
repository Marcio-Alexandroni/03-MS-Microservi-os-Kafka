package br.com.chamados.ticket.web;

import br.com.chamados.ticket.domain.Categoria;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AbrirChamadoRequest(
        @NotBlank(message = "nomeCliente e obrigatorio") String nomeCliente,
        @NotBlank(message = "email e obrigatorio") @Email(message = "email invalido") String email,
        @NotBlank(message = "telefone e obrigatorio") String telefone,
        @NotNull(message = "categoria e obrigatoria (TECNICO ou FINANCEIRO)") Categoria categoria,
        @NotBlank(message = "descricao e obrigatoria") String descricao) {
}
