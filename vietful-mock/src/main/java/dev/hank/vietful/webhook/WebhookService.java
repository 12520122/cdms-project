package dev.hank.vietful.webhook;

import dev.hank.vietful.entity.ProductEntity;
import dev.hank.vietful.entity.WebhookDelivery;
import dev.hank.vietful.entity.WebhookSubscriber;
import dev.hank.vietful.mapper.ProductMapper;
import dev.hank.vietful.repository.WebhookDeliveryRepository;
import dev.hank.vietful.repository.WebhookSubscriberRepository;
import java.net.URI;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.node.JsonNodeFactory;

@Service
public class WebhookService {
    public enum Event { CREATE, UPDATE, DEACTIVATE }

    private final Set<String> origins;
    private final WebhookSubscriberRepository subscribers;
    private final WebhookDeliveryRepository deliveries;

    public WebhookService(@Value("${webhook.allowed-origins}") Set<String> origins,
                          WebhookSubscriberRepository subscribers, WebhookDeliveryRepository deliveries) {
        this.origins = origins;
        this.subscribers = subscribers;
        this.deliveries = deliveries;
    }

    boolean allowed(URI uri) {
        return uri.getHost() != null && uri.getUserInfo() == null && uri.getFragment() == null
                && ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                && origins.contains(uri.getScheme() + "://" + uri.getRawAuthority());
    }

    @Transactional
    public boolean subscribe(String endpoint) {
        try {
            if (!allowed(URI.create(endpoint))) return false;
        } catch (IllegalArgumentException ex) {
            return false;
        }
        subscribers.lockEndpoint(endpoint);
        if (!subscribers.existsByEndpoint(endpoint)) {
            subscribers.save(new WebhookSubscriber(endpoint));
        }
        return true;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(Event type, ProductEntity product) {
        var endpoints = subscribers.findAll();
        if (endpoints.isEmpty()) return;
        var payload = JsonNodeFactory.instance.objectNode()
                .put("eventId", UUID.randomUUID().toString())
                .put("eventType", type.name());
        payload.set("product", ProductMapper.toJson(product));
        for (var subscriber : endpoints) {
            deliveries.save(new WebhookDelivery(subscriber.getEndpoint(), payload));
        }
    }

    @Transactional
    public Optional<WebhookDelivery> claim() {
        var delivery = deliveries.nextDue();
        delivery.ifPresent(WebhookDelivery::claim);
        return delivery;
    }

    @Transactional
    public void finish(WebhookDelivery attempt, boolean success) {
        var delivery = deliveries.findById(attempt.getId()).orElseThrow();
        if (delivery.getAttempts() == attempt.getAttempts()) delivery.finish(success);
    }
}
