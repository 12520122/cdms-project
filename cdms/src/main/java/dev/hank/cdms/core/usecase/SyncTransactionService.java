package dev.hank.cdms.core.usecase;

import dev.hank.cdms.dto.request.ProductCommand;
import dev.hank.cdms.dto.response.SyncOutcome;
import dev.hank.cdms.dto.response.WriteResult;
import dev.hank.cdms.entity.ProductEntity;
import dev.hank.cdms.entity.SyncRequestEntity;
import dev.hank.cdms.repository.ProductRepository;
import dev.hank.cdms.repository.SyncRequest;
import dev.hank.cdms.repository.SyncRequestRepository;
import dev.hank.cdms.restapi.controller.uidto.response.ProductResponse;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class SyncTransactionService {
    private static final int IDEMPOTENCY_KEY = 1;
    static final int PARTNER_SKU = 2;
    static final int PRODUCT_ID = 3;

    private final ProductRepository products;
    private final ProductSnapshotService snapshots;
    private final SyncRequestRepository requests;
    private final ObjectMapper mapper;

    @Transactional
    public Optional<SyncRequest> reserve(ProductCommand command) {
        String key = command.idempotencyKey();
        String partnerSku = command.payload().getPartnerSKU();
        Integer productId = command.productId();

        // Acquire in a fixed order even when neither request nor product exists yet.
        requests.lockKey(IDEMPOTENCY_KEY, key);
        if (requests.existsByIdempotencyKey(key)) {
            return Optional.empty();
        }
        requests.lockKey(PARTNER_SKU, partnerSku);
        if (productId != null) {
            requests.lockKey(PRODUCT_ID, productId.toString());
            products.findLockedById(productId);
        }
        if (requests.hasPendingRequest(productId, partnerSku)) {
            return Optional.empty();
        }

        String json = mapper.writeValueAsString(command.payload());
        var request = new SyncRequestEntity(key, command.operation(), productId, json, requests.hashPayload(json));
        return Optional.of(SyncRequest.from(requests.save(request)));
    }

    @Transactional(readOnly = true)
    public Optional<SyncRequest> findMatching(ProductCommand command) {
        String json = mapper.writeValueAsString(command.payload());
        return requests.findMatching(command.idempotencyKey(), command.operation().name(), command.productId(), json)
                .map(SyncRequest::from);
    }

    @Transactional
    public void recordWrite(long requestId, WriteResult result) {
        var request = requests.findLockedByRequestId(requestId).orElseThrow();
        if (!"PROCESSING".equals(request.getStatus())) {
            return;
        }
        Integer acceptedId = result instanceof WriteResult.Accepted accepted ? accepted.productId() : null;
        request.recordWrite(result.transactionId(), acceptedId);
    }

    @Transactional
    public Optional<SyncRequest> claimNext() {
        return requests.findNextForRecovery().map(request -> {
            request.claimForRecovery();
            return SyncRequest.from(request);
        });
    }

    @Transactional
    public ProductResponse finish(SyncRequest job, SyncOutcome outcome, String error, JsonNode product) {
        Integer confirmedId = product == null ? null : product.get("productId").asInt();
        Optional<ProductEntity> snapshot = confirmedId == null
                ? Optional.empty() : products.findLockedById(confirmedId);
        var request = requests.findLockedByRequestId(job.requestId()).orElseThrow();
        if (!job.status().equals(request.getStatus()) || job.retryCount() != request.getRetryCount()) {
            return ProductResponse.conflict("RECOVERY_IN_PROGRESS");
        }

        ProductResponse result = ProductResponse.sync(job.requestId(), outcome, product);
        request.finish(confirmedId, outcome.status(), outcome.httpStatus().value(), result.body().toString(), error);
        if (product != null) {
            snapshots.save(snapshot, product, request.getPartnerTransactionId());
        }
        return result;
    }
}
