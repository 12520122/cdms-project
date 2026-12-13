package dev.hank.cdms.core.usecase;

import dev.hank.cdms.repository.SyncRequest;
import dev.hank.cdms.restapi.controller.uidto.response.ProductResponse;
import org.springframework.http.HttpStatusCode;

public interface RecoveryService {

    void recoverNext();

    ProductResponse verify(SyncRequest job, Integer expectedId, boolean acknowledged);

    ProductResponse unknown(SyncRequest job, String reason);

    ProductResponse failed(SyncRequest job, HttpStatusCode code, String reason);
}
