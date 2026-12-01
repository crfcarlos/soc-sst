package br.com.soc.sst.infrastructure.persistence.mysql.mapper;

import br.com.soc.sst.domain.model.Epi;
import br.com.soc.sst.infrastructure.persistence.mysql.entity.EpiJpaEntity;

import java.util.UUID;

public final class EpiJpaMapper {

    private EpiJpaMapper() {
    }

    public static Epi toDomain(EpiJpaEntity entity) {
        return new Epi(
                UUID.fromString(entity.getId()),
                entity.getCodigo(),
                entity.getDescricao(),
                entity.getCa(),
                entity.isAtivo()
        );
    }

    public static EpiJpaEntity toEntity(Epi domain) {
        return new EpiJpaEntity(
                domain.getId().toString(),
                domain.getCodigo(),
                domain.getDescricao(),
                domain.getCa(),
                domain.isAtivo()
        );
    }
}
