package dev.hank.vietful.webhook;

import dev.hank.vietful.entity.WebhookDelivery;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class WebhookDispatcher {
    private final WebhookService webhooks;
    private final RestClient client;

    public WebhookDispatcher(WebhookService webhooks) {
        this.webhooks = webhooks;
        var transport = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var factory = new JdkClientHttpRequestFactory(transport);
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    @Scheduled(fixedDelayString = "${webhook.delay:1000}")
    public void dispatch() {
        for (int i = 0; i < 50; i++) {
            var delivery = webhooks.claim();
            if (delivery.isEmpty()) return;
            var attempt = delivery.get();
            boolean success = send(attempt);
            webhooks.finish(attempt, success);
            if (!success) log.warn("Webhook delivery {} failed on attempt {}", attempt.getId(), attempt.getAttempts());
        }
    }

    private boolean send(WebhookDelivery delivery) {
        URI endpoint = URI.create(delivery.getEndpoint());
        if (!webhooks.allowed(endpoint)) return false;
        try {
            return client.post().uri(endpoint).contentType(MediaType.APPLICATION_JSON)
                    .body(delivery.getPayload().toString().getBytes(StandardCharsets.UTF_8))
                    .exchange((request, response) -> response.getStatusCode().is2xxSuccessful());
        } catch (RestClientException ex) {
            return false;
        }
    }
}
