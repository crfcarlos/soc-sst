package br.com.soc.sst.domain.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Value Object / Enum que representa a situação de validade do
 * Atestado de Saúde Ocupacional (ASO) com base na data de referência.
 */
public enum StatusAso {

    VALIDO,
    VENCIDO;

    /**
     * Avalia o status do ASO em relação à data atual do sistema.
     */
    public static StatusAso avaliar(LocalDate dataValidadeAso) {
        return avaliar(dataValidadeAso, LocalDate.now());
    }

    /**
     * Avalia o status do ASO em relação a uma data de referência explícita.
     * Um ASO é considerado VÁLIDO até (e incluindo) a data de validade;
     * após essa data, passa a VENCIDO.
     */
    public static StatusAso avaliar(LocalDate dataValidadeAso, LocalDate dataReferencia) {
        Objects.requireNonNull(dataValidadeAso, "A data de validade do ASO é obrigatória");
        Objects.requireNonNull(dataReferencia, "A data de referência é obrigatória");

        return dataValidadeAso.isBefore(dataReferencia) ? VENCIDO : VALIDO;
    }

    public boolean isValido() {
        return this == VALIDO;
    }

    public boolean isVencido() {
        return this == VENCIDO;
    }
}
