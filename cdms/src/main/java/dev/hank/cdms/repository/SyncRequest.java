package dev.hank.cdms.repository;

import dev.hank.cdms.entity.SyncRequestEntity;

public record SyncRequest(long requestId, Integer productId, String requestPayload, String status,
                          int retryCount, boolean writeAcknowledged, Integer responseCode, String responsePayload) {

    public static SyncRequest from(SyncRequestEntity entity) {
        return new SyncRequest(entity.getRequestId(), entity.getProductId(), entity.getRequestPayload(),
                entity.getStatus(), entity.getRetryCount(), entity.isWriteAcknowledged(),
                entity.getResponseCode(), entity.getResponsePayload());
    }

    public boolean isRecovery() {
        return retryCount > 0;
    }
}
