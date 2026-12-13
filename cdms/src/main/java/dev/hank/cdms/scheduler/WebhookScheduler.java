package dev.hank.cdms.scheduler;

import dev.hank.cdms.client.VietfulClient;
import dev.hank.cdms.core.usecase.WebhookService;
import dev.hank.cdms.core.usecase.WebhookService.Job;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebhookScheduler {
    private final WebhookService webhooks;
    private final VietfulClient vietful;
    private final ObjectMapper mapper;

    @Scheduled(fixedDelayString = "${webhook.delay:1000}")
    public void poll() {
        for (int i = 0; i < 50; i++) {
            var job = webhooks.claim();
            if (job.isEmpty()) return;
            refresh(job.get());
        }
    }

    // Delivery order is not a product version. Only the authoritative GET can update the snapshot.
    private void refresh(Job job) {
        try {
            var response = vietful.fetchForVerification(job.partnerSku());
            JsonNode actual = response.readSucceeded() ? mapper.readTree(response.body()) : null;
            if (actual != null && actual.path("productId").isInt()
                    && actual.get("productId").asInt() == job.productId()
                    && actual.path("sku").isString()
                    && job.partnerSku().equals(actual.path("partnerSKU").asString(""))) {
                webhooks.finish(job, actual, response.transactionId());
                return;
            }
        } catch (RestClientException | JacksonException ex) {
            log.warn("Vietful verification failed for webhook {} ({})", job.id(), ex.getClass().getSimpleName());
        }
        webhooks.finish(job, null, null);
    }
}
