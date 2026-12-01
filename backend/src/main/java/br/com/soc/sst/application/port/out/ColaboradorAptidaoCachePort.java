package br.com.soc.sst.application.port.out;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;

import java.util.Optional;

/**
 * Porta de saída para cache da consulta de aptidão/status do ASO de colaboradores.
 */
public interface ColaboradorAptidaoCachePort {

    Optional<ColaboradorAptidao> buscarPorMatricula(String matricula);

    void armazenar(String matricula, ColaboradorAptidao aptidao);

    void invalidar(String matricula);

    /**
     * Implementação nula (no-op) útil para cenários sem cache ou testes isolados.
     */
    static ColaboradorAptidaoCachePort noOp() {
        return new ColaboradorAptidaoCachePort() {
            @Override
            public Optional<ColaboradorAptidao> buscarPorMatricula(String matricula) {
                return Optional.empty();
            }

            @Override
            public void armazenar(String matricula, ColaboradorAptidao aptidao) {
                // no-op
            }

            @Override
            public void invalidar(String matricula) {
                // no-op
            }
        };
    }
}
