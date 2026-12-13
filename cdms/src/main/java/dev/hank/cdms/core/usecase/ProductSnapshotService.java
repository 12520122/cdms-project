package dev.hank.cdms.core.usecase;

import dev.hank.cdms.entity.ProductEntity;
import dev.hank.cdms.mapper.ProductMapper;
import dev.hank.cdms.repository.ProductRepository;
import dev.hank.cdms.repository.SyncRequestRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
public class ProductSnapshotService {
    private final ProductRepository products;
    private final SyncRequestRepository requests;

    @Transactional(propagation = Propagation.MANDATORY)
    public void save(Optional<ProductEntity> current, JsonNode product, String transactionId) {
        String hash = requests.hashPayload(product.toString());
        if (current.isPresent() && hash.equals(current.get().getPayloadHash())) return;

        var entity = current.orElseGet(() -> new ProductEntity(product.get("productId").asInt()));
        ProductMapper.apply(entity, product);
        entity.recordSync(hash, transactionId);
        if (current.isEmpty()) products.save(entity);
    }
}
