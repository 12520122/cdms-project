package dev.hank.vietful.core.usecase.impl;

import dev.hank.vietful.core.usecase.ProductCreationService;
import dev.hank.vietful.core.usecase.ProductService;
import dev.hank.vietful.entity.ProductEntity;
import dev.hank.vietful.webhook.WebhookService;
import dev.hank.vietful.webhook.WebhookService.Event;
import dev.hank.vietful.mapper.ProductMapper;
import dev.hank.vietful.repository.ProductRepository;
import dev.hank.vietful.repository.ProductSpecifications;
import dev.hank.vietful.restapi.controller.uidto.request.ProductSaveRequest;
import dev.hank.vietful.restapi.controller.uidto.request.ProductSearchRequest;
import dev.hank.vietful.restapi.controller.uidto.response.CreateProductResponse;
import dev.hank.vietful.restapi.controller.uidto.response.ProductResponse;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductCreationService creationService;
    private final WebhookService webhooks;
    private final ProductRepository productRepository;
    private final Validator validator;

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getProducts(ProductSearchRequest filter) {
        var page = productRepository.findBy(ProductSpecifications.matching(filter),
                query -> query.slice(filter.pageRequest()));
        return page.stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductResponse> getProductDetails(String partnerSku) {
        return productRepository.findByPartnerSku(partnerSku).map(this::toResponse);
    }

    @Override
    public List<CreateProductResponse> createProducts(List<ProductSaveRequest> requests) {
        return requests.stream().map(this::createProduct).toList();
    }

    @Override
    @Transactional
    public boolean updateProduct(int id, ProductSaveRequest request) {
        var existing = productRepository.findLockedById(id);
        if (existing.isEmpty() || !request.getPartnerSKU().equals(existing.get().getPartnerSku())) {
            return false;
        }

        ProductEntity product = existing.get();
        var before = ProductMapper.toJson(product);
        ProductMapper.apply(product, request.getPayload());
        if (!before.equals(ProductMapper.toJson(product))) {
            webhooks.enqueue(Event.UPDATE, product);
        }
        return true;
    }

    @Override
    @Transactional
    public boolean setProductActive(int id, boolean active) {
        var existing = productRepository.findLockedById(id);
        if (existing.isEmpty()) {
            return false;
        }

        ProductEntity product = existing.get();
        if (Boolean.valueOf(active).equals(product.getActive())) return true;
        product.setActive(active);
        if (!active) webhooks.enqueue(Event.DEACTIVATE, product);
        return true;
    }

    // Vietful reports validation errors per item, including partially successful batches.
    private CreateProductResponse createProduct(ProductSaveRequest request) {
        if (request == null || !validator.validate(request, ProductSaveRequest.Create.class).isEmpty()) {
            return CreateProductResponse.invalid();
        }
        return creationService.create(request);
    }

    private ProductResponse toResponse(ProductEntity product) {
        return new ProductResponse(ProductMapper.toJson(product));
    }
}
