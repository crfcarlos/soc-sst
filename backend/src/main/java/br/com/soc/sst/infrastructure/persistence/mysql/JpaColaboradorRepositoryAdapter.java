package br.com.soc.sst.infrastructure.persistence.mysql;

import br.com.soc.sst.application.port.out.ColaboradorAptidaoCachePort;
import br.com.soc.sst.application.port.out.ColaboradorRepositoryPort;
import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.infrastructure.persistence.mysql.entity.ColaboradorJpaEntity;
import br.com.soc.sst.infrastructure.persistence.mysql.mapper.ColaboradorJpaMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JPA/Hibernate para persistência de colaboradores em MySQL.
 */
@ApplicationScoped
public class JpaColaboradorRepositoryAdapter implements ColaboradorRepositoryPort {

    @PersistenceContext(unitName = "sstPU")
    private EntityManager entityManager;

    private ColaboradorAptidaoCachePort aptidaoCache;

    public JpaColaboradorRepositoryAdapter() {
    }

    @Inject
    public JpaColaboradorRepositoryAdapter(ColaboradorAptidaoCachePort aptidaoCache) {
        this.aptidaoCache = aptidaoCache;
    }

    @Override
    public Optional<Colaborador> buscarPorMatricula(String matricula) {
        if (matricula == null || matricula.isBlank()) {
            return Optional.empty();
        }
        List<ColaboradorJpaEntity> resultado = entityManager.createQuery(
                        "SELECT c FROM ColaboradorJpaEntity c WHERE UPPER(c.matricula) = UPPER(:matricula)",
                        ColaboradorJpaEntity.class
                )
                .setParameter("matricula", matricula.trim())
                .setMaxResults(1)
                .getResultList();

        return resultado.stream().findFirst().map(ColaboradorJpaMapper::toDomain);
    }

    @Override
    public boolean existePorMatricula(String matricula) {
        if (matricula == null || matricula.isBlank()) {
            return false;
        }
        Long count = entityManager.createQuery(
                        "SELECT COUNT(c) FROM ColaboradorJpaEntity c WHERE UPPER(c.matricula) = UPPER(:matricula)",
                        Long.class
                )
                .setParameter("matricula", matricula.trim())
                .getSingleResult();
        return count != null && count > 0;
    }

    @Override
    public Optional<Colaborador> buscarPorId(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        ColaboradorJpaEntity entity = entityManager.find(ColaboradorJpaEntity.class, id.toString());
        return Optional.ofNullable(entity).map(ColaboradorJpaMapper::toDomain);
    }

    @Override
    public List<Colaborador> listarTodos() {
        return entityManager.createQuery(
                        "SELECT c FROM ColaboradorJpaEntity c ORDER BY c.nome",
                        ColaboradorJpaEntity.class
                )
                .getResultList()
                .stream()
                .map(ColaboradorJpaMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public Colaborador salvar(Colaborador colaborador) {
        ColaboradorJpaEntity entity = ColaboradorJpaMapper.toEntity(colaborador);
        ColaboradorJpaEntity managed = entityManager.merge(entity);
        entityManager.flush();

        if (aptidaoCache != null) {
            aptidaoCache.invalidar(colaborador.getMatricula());
        }
        return ColaboradorJpaMapper.toDomain(managed);
    }
}
