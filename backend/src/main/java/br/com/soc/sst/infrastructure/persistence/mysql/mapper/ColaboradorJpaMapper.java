package br.com.soc.sst.infrastructure.persistence.mysql.mapper;

import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.infrastructure.persistence.mysql.entity.ColaboradorJpaEntity;

import java.util.UUID;

public final class ColaboradorJpaMapper {

    private ColaboradorJpaMapper() {
    }

    public static Colaborador toDomain(ColaboradorJpaEntity entity) {
        return new Colaborador(
                UUID.fromString(entity.getId()),
                entity.getNome(),
                entity.getMatricula(),
                entity.getCargo(),
                entity.getDataValidadeAso(),
                entity.isAtivo()
        );
    }

    public static ColaboradorJpaEntity toEntity(Colaborador domain) {
        return new ColaboradorJpaEntity(
                domain.getId().toString(),
                domain.getNome(),
                domain.getMatricula(),
                domain.getCargo(),
                domain.getDataValidadeAso(),
                domain.isAtivo()
        );
    }
}
