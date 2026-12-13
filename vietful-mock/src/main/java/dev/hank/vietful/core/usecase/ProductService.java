package dev.hank.vietful.core.usecase;

import dev.hank.vietful.restapi.controller.uidto.request.ProductSaveRequest;
import dev.hank.vietful.restapi.controller.uidto.request.ProductSearchRequest;
import dev.hank.vietful.restapi.controller.uidto.response.CreateProductResponse;
import dev.hank.vietful.restapi.controller.uidto.response.ProductResponse;
import java.util.List;
import java.util.Optional;

public interface ProductService {

    List<ProductResponse> getProducts(ProductSearchRequest filter);

    Optional<ProductResponse> getProductDetails(String partnerSku);

    List<CreateProductResponse> createProducts(List<ProductSaveRequest> requests);

    boolean updateProduct(int id, ProductSaveRequest request);

    boolean setProductActive(int id, boolean active);
}
