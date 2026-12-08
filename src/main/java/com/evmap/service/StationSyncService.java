package com.evmap.service;

import com.evmap.dto.PagedResponse;
import com.evmap.dto.sync.SyncLogDto;
import com.evmap.dto.sync.SyncRequest;

public interface StationSyncService {
    SyncLogDto syncOpenChargeMap(SyncRequest request, Long triggeredByUserId, String syncMode);
    PagedResponse<SyncLogDto> getSyncLogs(int page, int size);
    SyncLogDto getLatestSyncLog();
}
