package dev.hank.cdms.scheduler;

import dev.hank.cdms.core.usecase.RecoveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RecoveryScheduler {
    private final RecoveryService recovery;

    @Scheduled(fixedDelayString = "${recovery.delay}")
    public void poll() {
        recovery.recoverNext();
    }
}
