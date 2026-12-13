package dev.hank.vietful.restapi.controller.uidto.request;

import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.BindParam;

public record ProductSearchRequest(
        @BindParam("Keyword") String keyword,
        @BindParam("PartnerSKUs") String partnerSkus,
        @BindParam("SKUs") String skus,
        @BindParam("PageIndex") @Min(0) Integer pageIndex,
        @BindParam("PageSize") @Min(1) Integer pageSize) {

    public ProductSearchRequest {
        keyword = keyword == null ? "" : keyword;
        partnerSkus = partnerSkus == null ? "" : partnerSkus;
        skus = skus == null ? "" : skus;
        pageIndex = pageIndex == null ? 0 : pageIndex;
        pageSize = pageSize == null ? 10 : pageSize;
    }

    public PageRequest pageRequest() {
        return PageRequest.of(pageIndex, pageSize, Sort.by("id"));
    }
}
