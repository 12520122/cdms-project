package dev.hank.vietful.core.usecase;

import dev.hank.vietful.entity.ProductEntity;
import dev.hank.vietful.webhook.WebhookService;
import dev.hank.vietful.webhook.WebhookService.Event;
import dev.hank.vietful.mapper.ProductMapper;
import dev.hank.vietful.repository.ProductRepository;
import dev.hank.vietful.restapi.controller.uidto.request.ProductSaveRequest;
import dev.hank.vietful.restapi.controller.uidto.response.CreateProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.node.JsonNodeFactory;

@Service
@RequiredArgsConstructor
public class ProductCreationService implements ApplicationRunner {
    private final WebhookService webhooks;
    private final ProductRepository products;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        products.lockPartnerSku("P1001");
        if (products.existsById(1001) || products.existsByPartnerSku("P1001")) {
            return;
        }
        ProductEntity sample = new ProductEntity(1001);
        sample.setPartnerSku("P1001");
        sample.setSku("SKU1001");
        sample.setProductName("Original");
        sample.setActive(true);
        sample.setAdditionalFields(JsonNodeFactory.instance.objectNode());
        products.save(sample);
    }

    // Each item commits independently so one duplicate does not roll back the batch.
    @Transactional
    public CreateProductResponse create(ProductSaveRequest request) {
        String partnerSku = request.getPartnerSKU();
        products.lockPartnerSku(partnerSku);
        if (products.existsByPartnerSku(partnerSku)) {
            return CreateProductResponse.duplicate(request.getSku(), partnerSku);
        }

        int id = products.nextProductId();
        ProductEntity product = new ProductEntity(id);
        ProductMapper.apply(product, request.getPayload());
        product.setActive(true);
        products.save(product);
        webhooks.enqueue(Event.CREATE, product);
        return CreateProductResponse.created(id, request.getSku(), partnerSku);
    }
}
