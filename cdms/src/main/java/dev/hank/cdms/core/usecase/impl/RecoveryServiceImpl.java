package dev.hank.cdms.core.usecase.impl;

import dev.hank.cdms.client.VietfulClient;
import dev.hank.cdms.core.usecase.RecoveryService;
import dev.hank.cdms.core.usecase.SyncTransactionService;
import dev.hank.cdms.dto.response.SyncOutcome;
import dev.hank.cdms.repository.SyncRequest;
import dev.hank.cdms.restapi.controller.uidto.response.ProductResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class RecoveryServiceImpl implements RecoveryService {
    private final SyncTransactionService transactions;
    private final VietfulClient vietful;
    private final ObjectMapper mapper;
    private final int retryLimit;

    public RecoveryServiceImpl(SyncTransactionService transactions, VietfulClient vietful,
                           ObjectMapper mapper, @Value("${recovery.limit}") int retryLimit) {
        this.transactions = transactions;
        this.vietful = vietful;
        this.mapper = mapper;
        this.retryLimit = retryLimit;
    }

    @Override
    public void recoverNext() {
        transactions.claimNext().ifPresent(job -> verify(job, job.productId(), job.writeAcknowledged()));
    }

    @Override
    public ProductResponse verify(SyncRequest job, Integer expectedId, boolean acknowledged) {
        JsonNode desired = mapper.readTree(job.requestPayload());
        JsonNode actual;
        try {
            var response = vietful.fetchForVerification(desired.get("partnerSKU").asString());
            if (!response.readSucceeded()) {
                return unknown(job, "GET HTTP " + response.status().value());
            }
            actual = mapper.readTree(response.body());
        } catch (RestClientException | JacksonException ex) {
            return unknown(job, "GET " + ex.getClass().getSimpleName());
        }

        if (!validIdentity(actual, expectedId) || !ProductMatcher.matches(desired, actual, acknowledged)) {
            return unknown(job, "GET did not confirm requested state");
        }
        SyncOutcome outcome = job.isRecovery() ? SyncOutcome.RECONCILED : SyncOutcome.COMPLETED;
        return transactions.finish(job, outcome, null, actual);
    }

    private boolean validIdentity(JsonNode product, Integer expectedId) {
        if (product == null || !product.path("sku").isString() || !product.path("productId").isInt()) {
            return false;
        }
        int id = product.get("productId").asInt();
        return id > 0 && (expectedId == null || id == expectedId);
    }

    @Override
    public ProductResponse unknown(SyncRequest job, String reason) {
        if (job.isRecovery() && job.retryCount() >= retryLimit) {
            return transactions.finish(job, SyncOutcome.MANUAL_REVIEW, reason, null);
        }
        return transactions.finish(job, SyncOutcome.UNKNOWN_TIMEOUT, reason, null);
    }

    @Override
    public ProductResponse failed(SyncRequest job, HttpStatusCode code, String reason) {
        return transactions.finish(job, SyncOutcome.failed(code), reason, null);
    }
}
