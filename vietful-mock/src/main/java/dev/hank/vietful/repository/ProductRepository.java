package dev.hank.vietful.repository;

import dev.hank.vietful.entity.ProductEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<ProductEntity, Integer>,
        JpaSpecificationExecutor<ProductEntity> {

    Optional<ProductEntity> findByPartnerSku(String partnerSku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProductEntity> findLockedById(Integer id);

    boolean existsByPartnerSku(String partnerSku);

    @Query(value = "select nextval('mock_product_ids')", nativeQuery = true)
    int nextProductId();

    @Query(value = "select 1 from pg_advisory_xact_lock(1, hashtext(:partnerSku))", nativeQuery = true)
    int lockPartnerSku(String partnerSku);
}
