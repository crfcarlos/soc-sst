package br.com.soc.sst.infrastructure.cache.redis;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;
import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.domain.model.StatusAso;

import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Serializador JSON leve e determinístico para armazenar a projeção de aptidão
 * do colaborador no Redis de forma legível e independente de bibliotecas externas.
 */
final class ColaboradorAptidaoCacheSerializer {

    private static final Pattern STRING_FIELD = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    private static final Pattern BOOLEAN_FIELD = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(true|false)");

    private ColaboradorAptidaoCacheSerializer() {
    }

    static String serialize(ColaboradorAptidao item) {
        Colaborador c = item.colaborador();
        return "{"
                + "\"id\":\"" + escape(c.getId().toString()) + "\","
                + "\"nome\":\"" + escape(c.getNome()) + "\","
                + "\"matricula\":\"" + escape(c.getMatricula()) + "\","
                + "\"cargo\":\"" + escape(c.getCargo()) + "\","
                + "\"dataValidadeAso\":\"" + c.getDataValidadeAso() + "\","
                + "\"ativo\":" + c.isAtivo() + ","
                + "\"statusAso\":\"" + item.statusAso().name() + "\","
                + "\"apto\":" + item.apto() + ","
                + "\"dataReferencia\":\"" + item.dataReferencia() + "\""
                + "}";
    }

    static ColaboradorAptidao deserialize(String json) {
        UUID id = UUID.fromString(requireString(json, "id"));
        String nome = requireString(json, "nome");
        String matricula = requireString(json, "matricula");
        String cargo = requireString(json, "cargo");
        LocalDate dataValidadeAso = LocalDate.parse(requireString(json, "dataValidadeAso"));
        boolean ativo = requireBoolean(json, "ativo");
        StatusAso statusAso = StatusAso.valueOf(requireString(json, "statusAso"));
        boolean apto = requireBoolean(json, "apto");
        LocalDate dataReferencia = LocalDate.parse(requireString(json, "dataReferencia"));

        Colaborador colaborador = new Colaborador(id, nome, matricula, cargo, dataValidadeAso, ativo);
        return new ColaboradorAptidao(colaborador, statusAso, apto, dataReferencia);
    }

    private static String requireString(String json, String key) {
        Matcher matcher = STRING_FIELD.matcher(json);
        while (matcher.find()) {
            if (key.equals(matcher.group(1))) {
                return unescape(matcher.group(2));
            }
        }
        throw new IllegalArgumentException("Campo ausente no cache Redis: " + key);
    }

    private static boolean requireBoolean(String json, String key) {
        Matcher matcher = BOOLEAN_FIELD.matcher(json);
        while (matcher.find()) {
            if (key.equals(matcher.group(1))) {
                return Boolean.parseBoolean(matcher.group(2));
            }
        }
        throw new IllegalArgumentException("Campo booleano ausente no cache Redis: " + key);
    }

    private static String escape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String unescape(String value) {
        return value
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t");
    }
}
