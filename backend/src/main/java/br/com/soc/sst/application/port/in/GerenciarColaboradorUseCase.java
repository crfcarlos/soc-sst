package br.com.soc.sst.application.port.in;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;

import java.time.LocalDate;
import java.util.List;

/**
 * Porta de entrada (caso de uso) para gerenciamento CRUD de colaboradores
 * com exclusão lógica (inativação) preservando o histórico de SST.
 */
public interface GerenciarColaboradorUseCase {

    List<ColaboradorAptidao> listarTodos(Boolean apenasAtivos);

    ColaboradorAptidao criar(CriarColaboradorCommand command);

    ColaboradorAptidao atualizar(AtualizarColaboradorCommand command);

    ColaboradorAptidao inativar(String matricula);

    ColaboradorAptidao reativar(String matricula);

    record CriarColaboradorCommand(
            String matricula,
            String nome,
            String cargo,
            LocalDate dataValidadeAso,
            boolean ativo
    ) {
    }

    record AtualizarColaboradorCommand(
            String matricula,
            String nome,
            String cargo,
            LocalDate dataValidadeAso,
            boolean ativo
    ) {
    }
}
