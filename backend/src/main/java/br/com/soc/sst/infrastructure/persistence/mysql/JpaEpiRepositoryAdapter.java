package br.com.soc.sst.infrastructure.persistence.mysql;

import br.com.soc.sst.application.port.out.EpiRepositoryPort;
import br.com.soc.sst.domain.model.Epi;
import br.com.soc.sst.infrastructure.persistence.mysql.entity.EpiJpaEntity;
import br.com.soc.sst.infrastructure.persistence.mysql.mapper.EpiJpaMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA/Hibernate para persistência de EPIs em MySQL.
 */
@ApplicationScoped
public class JpaEpiRepositoryAdapter implements EpiRepositoryPort {

    @PersistenceContext(unitName = "sstPU")
    private EntityManager entityManager;

    @Override
    public Optional<Epi> buscarPorId(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        EpiJpaEntity entity = entityManager.find(EpiJpaEntity.class, id.toString());
        return Optional.ofNullable(entity).map(EpiJpaMapper::toDomain);
    }

    @Override
    public Optional<Epi> buscarPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return Optional.empty();
        }
        List<EpiJpaEntity> resultado = entityManager.createQuery(
                        "SELECT e FROM EpiJpaEntity e WHERE UPPER(e.codigo) = UPPER(:codigo)",
                        EpiJpaEntity.class
                )
                .setParameter("codigo", codigo.trim())
                .setMaxResults(1)
                .getResultList();

        return resultado.stream().findFirst().map(EpiJpaMapper::toDomain);
    }

    @Override
    public boolean existePorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return false;
        }
        Long count = entityManager.createQuery(
                        "SELECT COUNT(e) FROM EpiJpaEntity e WHERE UPPER(e.codigo) = UPPER(:codigo)",
                        Long.class
                )
                .setParameter("codigo", codigo.trim())
                .getSingleResult();
        return count != null && count > 0;
    }

    @Override
    public List<Epi> listarTodos() {
        return entityManager.createQuery(
                        "SELECT e FROM EpiJpaEntity e ORDER BY e.codigo",
                        EpiJpaEntity.class
                )
                .getResultList()
                .stream()
                .map(EpiJpaMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public Epi salvar(Epi epi) {
        EpiJpaEntity managed = entityManager.merge(EpiJpaMapper.toEntity(epi));
        entityManager.flush();
        return EpiJpaMapper.toDomain(managed);
    }
}
