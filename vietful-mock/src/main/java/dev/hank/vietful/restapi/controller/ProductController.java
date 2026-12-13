package dev.hank.vietful.restapi.controller;

import static dev.hank.vietful.http.ProductHttpStatus.*;

import dev.hank.vietful.core.usecase.ProductService;
import dev.hank.vietful.restapi.controller.uidto.request.ProductSaveRequest;
import dev.hank.vietful.restapi.controller.uidto.request.ProductSearchRequest;
import dev.hank.vietful.restapi.controller.uidto.response.CreateProductResponse;
import dev.hank.vietful.restapi.controller.uidto.response.ProductResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/Products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getProducts(@Valid @ModelAttribute ProductSearchRequest filter) {
        return ResponseEntity.status(READ_SUCCESS).body(productService.getProducts(filter));
    }

    @GetMapping("/{partnerSKU}")
    public ResponseEntity<ProductResponse> getProductDetails(@PathVariable String partnerSKU) {
        return productService.getProductDetails(partnerSKU)
                .map(product -> ResponseEntity.status(READ_SUCCESS).body(product))
                .orElseGet(() -> ResponseEntity.status(MISSING_PRODUCT).build());
    }

    @PostMapping
    public ResponseEntity<List<CreateProductResponse>> createProducts(
            @RequestBody @NotEmpty List<ProductSaveRequest> requests) {
        return ResponseEntity.status(CREATE_RESULT).body(productService.createProducts(requests));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateProduct(@PathVariable int id, @Valid @RequestBody ProductSaveRequest request) {
        return writeResponse(productService.updateProduct(id, request));
    }

    @PutMapping("/{id}/activate")
    public ResponseEntity<Void> activateProduct(@PathVariable int id) {
        return writeResponse(productService.setProductActive(id, true));
    }

    @PutMapping("/{id}/de-activate")
    public ResponseEntity<Void> deactivateProduct(@PathVariable int id) {
        return writeResponse(productService.setProductActive(id, false));
    }

    private ResponseEntity<Void> writeResponse(boolean updated) {
        return ResponseEntity.status(updateResult(updated)).build();
    }
}
