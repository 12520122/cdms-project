package dev.hank.cdms.core.usecase;

import dev.hank.cdms.entity.ProductEntity;
import dev.hank.cdms.entity.VietfulWebhookEntity;
import dev.hank.cdms.repository.ProductRepository;
import dev.hank.cdms.repository.SyncRequestRepository;
import dev.hank.cdms.repository.VietfulWebhookRepository;
import dev.hank.cdms.restapi.controller.uidto.request.VietfulWebhook;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
public class WebhookService {
    private static final int EVENT_ID = 4;
    private final VietfulWebhookRepository inbox;
    private final SyncRequestRepository requests;
    private final ProductRepository products;
    private final ProductSnapshotService snapshots;

    public record Job(long id, int attempt, int productId, String partnerSku, long revision) {}

    @Transactional
    public boolean accept(VietfulWebhook event) {
        requests.lockKey(EVENT_ID, event.eventId().toString());
        var existing = inbox.findByEventId(event.eventId());
        if (existing.isPresent()) {
            return existing.get().getEventType().equals(event.eventType())
                    && existing.get().getProduct().equals(event.product());
        }
        inbox.save(new VietfulWebhookEntity(event));
        return true;
    }

    @Transactional
    public Optional<Job> claim() {
        return inbox.nextDue().map(event -> {
            event.claim();
            long revision = products.findById(event.getProductId()).map(ProductEntity::getRevision).orElse(-1L);
            return new Job(event.getId(), event.getAttempts(), event.getProductId(), event.getPartnerSku(), revision);
        });
    }

    @Transactional
    public void finish(Job job, JsonNode actual, String transactionId) {
        var event = inbox.findLockedById(job.id()).orElseThrow();
        if (event.getProcessedAt() != null || event.getAttempts() != job.attempt()) return;
        if (actual == null) {
            event.retry();
            return;
        }

        // Use the same lock order as Excel, including before the first snapshot exists.
        requests.lockKey(SyncTransactionService.PARTNER_SKU, job.partnerSku());
        requests.lockKey(SyncTransactionService.PRODUCT_ID, Integer.toString(job.productId()));
        var current = products.findLockedById(job.productId());
        if (requests.hasPendingRequest(job.productId(), job.partnerSku())
                || current.map(ProductEntity::getRevision).orElse(-1L) != job.revision()) {
            event.retry();
            return;
        }
        snapshots.save(current, actual, transactionId);
        event.complete();
    }
}
