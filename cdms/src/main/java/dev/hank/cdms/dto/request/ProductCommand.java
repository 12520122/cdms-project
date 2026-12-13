package dev.hank.cdms.dto.request;

import dev.hank.cdms.core.enums.ProductOperation;
import dev.hank.cdms.restapi.controller.uidto.request.ProductSaveRequest;
import lombok.NonNull;

public record ProductCommand(
        @NonNull String idempotencyKey,
        @NonNull ProductOperation operation,
        Integer productId,
        @NonNull ProductSaveRequest payload
) {}
