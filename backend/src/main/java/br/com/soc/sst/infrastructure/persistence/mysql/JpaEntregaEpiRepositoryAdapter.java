package br.com.soc.sst.infrastructure.persistence.mysql;

import br.com.soc.sst.application.port.out.EntregaEpiRepositoryPort;
import br.com.soc.sst.domain.model.EntregaEpi;
import br.com.soc.sst.infrastructure.persistence.mysql.entity.EntregaEpiJpaEntity;
import br.com.soc.sst.infrastructure.persistence.mysql.mapper.EntregaEpiJpaMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.util.List;

/**
 * Adaptador JPA/Hibernate para persistência de entregas de EPI em MySQL.
 */
@ApplicationScoped
public class JpaEntregaEpiRepositoryAdapter implements EntregaEpiRepositoryPort {

    @PersistenceContext(unitName = "sstPU")
    private EntityManager entityManager;

    @Override
    @Transactional
    public EntregaEpi salvar(EntregaEpi entregaEpi) {
        EntregaEpiJpaEntity entity = EntregaEpiJpaMapper.toEntity(entregaEpi);
        entityManager.persist(entity);
        entityManager.flush();
        return EntregaEpiJpaMapper.toDomain(entity);
    }

    @Override
    public List<EntregaEpi> buscarPorMatriculaColaborador(String matriculaColaborador) {
        if (matriculaColaborador == null || matriculaColaborador.isBlank()) {
            return List.of();
        }
        return entityManager.createQuery(
                        "SELECT e FROM EntregaEpiJpaEntity e "
                                + "WHERE UPPER(e.matriculaColaborador) = UPPER(:matricula) "
                                + "ORDER BY e.dataEntrega DESC",
                        EntregaEpiJpaEntity.class
                )
                .setParameter("matricula", matriculaColaborador.trim())
                .getResultList()
                .stream()
                .map(EntregaEpiJpaMapper::toDomain)
                .toList();
    }
}
