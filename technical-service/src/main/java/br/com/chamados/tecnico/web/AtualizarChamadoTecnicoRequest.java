package br.com.chamados.tecnico.web;

import br.com.chamados.tecnico.domain.TipoConexao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record AtualizarChamadoTecnicoRequest(
        @NotNull(message = "tipoConexao e obrigatorio (FIBRA, RADIO ou CABO)") TipoConexao tipoConexao,
        @NotNull(message = "velocidadeContratada e obrigatoria")
        @Positive(message = "velocidadeContratada deve ser maior que zero") Integer velocidadeContratada,
        @NotNull(message = "velocidadeInformada e obrigatoria")
        @PositiveOrZero(message = "velocidadeInformada nao pode ser negativa") Integer velocidadeInformada,
        @NotNull(message = "possuiSinal e obrigatorio") Boolean possuiSinal,
        @NotBlank(message = "enderecoInstalacao e obrigatorio") String enderecoInstalacao,
        @NotNull(message = "necessitaVisita e obrigatorio") Boolean necessitaVisita) {
}
