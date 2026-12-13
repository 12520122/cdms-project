package dev.hank.cdms.repository;

import dev.hank.cdms.entity.ProductEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface ProductRepository extends JpaRepository<ProductEntity, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProductEntity> findLockedById(Integer id);
}
