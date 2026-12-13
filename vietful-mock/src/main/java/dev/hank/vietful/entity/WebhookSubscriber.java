package dev.hank.vietful.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "webhook_subscribers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WebhookSubscriber {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String endpoint;

    public WebhookSubscriber(String endpoint) {
        this.endpoint = endpoint;
    }
}
