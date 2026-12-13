package dev.hank.cdms.core.usecase;

import dev.hank.cdms.restapi.controller.uidto.request.ProductSaveRequest;
import dev.hank.cdms.restapi.controller.uidto.response.ProductResponse;

public interface SyncService {
    ProductResponse submit(String key, Integer productId, ProductSaveRequest request);
}
