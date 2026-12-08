package com.evmap.scheduler;

import com.evmap.dto.sync.SyncRequest;
import com.evmap.integration.openchargemap.OpenChargeMapClient;
import com.evmap.service.StationSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class StationSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(StationSyncScheduler.class);
    private final OpenChargeMapClient ocmClient;
    private final StationSyncService syncService;

    public StationSyncScheduler(OpenChargeMapClient ocmClient, StationSyncService syncService) {
        this.ocmClient = ocmClient;
        this.syncService = syncService;
    }

    @Scheduled(cron = "${evmap.openchargemap.sync-cron:0 0 */6 * * *}")
    public void scheduledSync() {
        if (!ocmClient.isApiKeyConfigured()) {
            return;
        }
        log.info("Running scheduled Open Charge Map synchronization...");
        SyncRequest req = new SyncRequest();
        req.setMaxResults(100);
        syncService.syncOpenChargeMap(req, null, "SCHEDULED");
    }
}
