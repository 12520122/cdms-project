package dev.hank.cdms.core.usecase.impl;

import dev.hank.cdms.client.VietfulClient;
import dev.hank.cdms.core.enums.ProductOperation;
import dev.hank.cdms.core.usecase.RecoveryService;
import dev.hank.cdms.core.usecase.SyncService;
import dev.hank.cdms.core.usecase.SyncTransactionService;
import dev.hank.cdms.dto.request.ProductCommand;
import dev.hank.cdms.dto.response.WriteResult;
import dev.hank.cdms.repository.SyncRequest;
import dev.hank.cdms.restapi.controller.uidto.request.ProductSaveRequest;
import dev.hank.cdms.restapi.controller.uidto.response.ProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@RequiredArgsConstructor
public class SyncServiceImpl implements SyncService {
    private final VietfulClient vietful;
    private final SyncTransactionService transactions;
    private final RecoveryService recovery;
    private final ObjectMapper mapper;

    @Override
    public ProductResponse submit(String key, Integer productId, ProductSaveRequest request) {
        var operation = productId == null ? ProductOperation.CREATE : ProductOperation.UPDATE;
        var command = new ProductCommand(key, operation, productId, request);
        if (command.idempotencyKey().isBlank() || command.idempotencyKey().length() > 255
                || (command.productId() != null && command.productId() <= 0)) {
            return ProductResponse.badRequest("INVALID_REQUEST");
        }
        var reservation = transactions.reserve(command);
        if (reservation.isEmpty()) {
            return transactions.findMatching(command).map(this::replay)
                    .orElseGet(() -> ProductResponse.conflict("KEY_CONFLICT_OR_PRODUCT_BUSY"));
        }

        SyncRequest job = reservation.get();
        WriteResult result;
        try {
            result = vietful.write(command);
        } catch (RestClientException | JacksonException ex) {
            return recovery.unknown(job, command.operation() + " " + ex.getClass().getSimpleName());
        }

        transactions.recordWrite(job.requestId(), result);
        return switch (result) {
            case WriteResult.Accepted accepted -> recovery.verify(job, accepted.productId(), true);
            case WriteResult.Rejected rejected -> recovery.failed(job, rejected.code(), rejected.error());
            case WriteResult.Unknown unknown -> recovery.unknown(job, unknown.reason());
        };
    }

    private ProductResponse replay(SyncRequest job) {
        if (job.responsePayload() == null) {
            return ProductResponse.conflict(job.status());
        }
        return new ProductResponse(HttpStatusCode.valueOf(job.responseCode()), mapper.readTree(job.responsePayload()));
    }
}
