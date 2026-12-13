package dev.hank.cdms.restapi.controller;

import dev.hank.cdms.core.usecase.WebhookService;
import dev.hank.cdms.restapi.controller.uidto.request.VietfulWebhook;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class VietfulWebhookController {
    private final WebhookService webhooks;

    @PostMapping("/api/v1/webhooks/vietful")
    public ResponseEntity<Void> receive(@Valid @RequestBody VietfulWebhook event) {
        return webhooks.accept(event) ? ResponseEntity.accepted().build()
                : ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
