package dev.hank.vietful.restapi.controller;

import dev.hank.vietful.http.ProductHttpStatus;
import dev.hank.vietful.webhook.WebhookService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WebhookSubscriberController {
    private final WebhookService webhooks;

    public record Subscription(@NotBlank @Size(max = 1024) String endpoint) {}

    @PostMapping("/api/v1/WebhookSubscribers")
    public ResponseEntity<Void> subscribe(@Valid @RequestBody Subscription request) {
        if (!webhooks.subscribe(request.endpoint())) {
            return ResponseEntity.status(ProductHttpStatus.INVALID_REQUEST).build();
        }
        return ResponseEntity.noContent().build();
    }
}
