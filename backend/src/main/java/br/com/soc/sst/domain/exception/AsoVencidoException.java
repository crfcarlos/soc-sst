package br.com.soc.sst.domain.exception;

import java.time.LocalDate;

/**
 * Exceção de domínio lançada quando um colaborador apresenta ASO vencido
 * durante a verificação de aptidão ocupacional.
 */
public class AsoVencidoException extends DomainException {

    private final String matricula;
    private final LocalDate dataValidadeAso;

    public AsoVencidoException(String matricula, LocalDate dataValidadeAso) {
        super(String.format(
                "Colaborador de matrícula '%s' possui ASO vencido desde %s.",
                matricula,
                dataValidadeAso
        ));
        this.matricula = matricula;
        this.dataValidadeAso = dataValidadeAso;
    }

    public String getMatricula() {
        return matricula;
    }

    public LocalDate getDataValidadeAso() {
        return dataValidadeAso;
    }
}
