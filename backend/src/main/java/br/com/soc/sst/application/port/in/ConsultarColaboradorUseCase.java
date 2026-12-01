package br.com.soc.sst.application.port.in;

import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.domain.model.StatusAso;

import java.time.LocalDate;

/**
 * Porta de entrada (caso de uso) para consulta de colaboradores e verificação
 * de aptidão ocupacional baseada no status do ASO.
 */
public interface ConsultarColaboradorUseCase {

    /**
     * Consulta os dados do colaborador e calcula o status do ASO e a aptidão na data atual.
     */
    ColaboradorAptidao consultarPorMatricula(String matricula);

    /**
     * Consulta o colaborador e valida formalmente sua aptidão, lançando exceções de domínio
     * caso esteja inativo ou possua ASO vencido.
     */
    ColaboradorAptidao consultarVerificandoAptidao(String matricula);

    record ColaboradorAptidao(
            Colaborador colaborador,
            StatusAso statusAso,
            boolean apto,
            LocalDate dataReferencia
    ) {
    }
}
