package br.com.soc.sst.infrastructure.persistence.mysql.mapper;

import br.com.soc.sst.domain.model.EntregaEpi;
import br.com.soc.sst.infrastructure.persistence.mysql.entity.EntregaEpiJpaEntity;

import java.util.UUID;

public final class EntregaEpiJpaMapper {

    private EntregaEpiJpaMapper() {
    }

    public static EntregaEpi toDomain(EntregaEpiJpaEntity entity) {
        return new EntregaEpi(
                UUID.fromString(entity.getId()),
                entity.getMatriculaColaborador(),
                UUID.fromString(entity.getEpiId()),
                entity.getDataEntrega(),
                entity.getStatus()
        );
    }

    public static EntregaEpiJpaEntity toEntity(EntregaEpi domain) {
        return new EntregaEpiJpaEntity(
                domain.getId().toString(),
                domain.getMatriculaColaborador(),
                domain.getEpiId().toString(),
                domain.getDataEntrega(),
                domain.getStatus()
        );
    }
}
