package com.csm.mushafi.download;

import com.csm.mushafi.data.DownloadEntity;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Builds the per-surah UI state from download rows without hiding recoverable records. */
public final class SurahDownloadIndex {
    public final Map<Integer, DownloadEntity> items;
    public final Map<Integer, DownloadEntity> completed;
    public final boolean hasActiveDownloads;

    private SurahDownloadIndex(Map<Integer, DownloadEntity> items,
                               Map<Integer, DownloadEntity> completed,
                               boolean hasActiveDownloads) {
        this.items = items;
        this.completed = completed;
        this.hasActiveDownloads = hasActiveDownloads;
    }

    public static SurahDownloadIndex from(List<DownloadEntity> records) {
        Map<Integer, DownloadEntity> items = new HashMap<>();
        Map<Integer, DownloadEntity> completed = new HashMap<>();
        boolean active = false;
        for (DownloadEntity item : records) {
            if (DownloadEntity.COMPLETED.equals(item.state)) {
                if (item.path != null && new File(item.path).isFile()) {
                    completed.put(item.surah, item);
                    items.put(item.surah, item);
                } else {
                    // Keep the stale row so the visible button can requeue it instead of attempting
                    // an ignored insert against the unique (server, surah) database constraint.
                    items.put(item.surah, item);
                }
            } else {
                items.put(item.surah, item);
                if (DownloadEntity.QUEUED.equals(item.state) || DownloadEntity.RUNNING.equals(item.state)) {
                    active = true;
                }
            }
        }
        return new SurahDownloadIndex(items, completed, active);
    }
}
