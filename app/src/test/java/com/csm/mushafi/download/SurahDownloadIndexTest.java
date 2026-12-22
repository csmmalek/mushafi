package com.csm.mushafi.download;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.csm.mushafi.data.DownloadEntity;

import org.junit.Test;

import java.io.File;
import java.util.Collections;
import java.util.Arrays;

public class SurahDownloadIndexTest {

    @Test
    public void completedRowWithMissingFileRemainsAvailableForRequeue() throws Exception {
        DownloadEntity stale = new DownloadEntity();
        stale.surah = 12;
        stale.state = DownloadEntity.COMPLETED;
        File tempDirectory = java.nio.file.Files.createTempDirectory("mushafi-missing-").toFile();
        tempDirectory.deleteOnExit();
        File missing = new File(tempDirectory, "12.mp3");
        stale.path = missing.getAbsolutePath();

        SurahDownloadIndex index = SurahDownloadIndex.from(Collections.singletonList(stale));

        assertSame("the existing unique row must reach the download button for retry", stale,
                index.items.get(12));
        assertFalse("a missing audio file is not playable offline", index.completed.containsKey(12));
        assertFalse(index.hasActiveDownloads);
    }

    @Test
    public void completedRowWithExistingFileIsMarkedPlayable() throws Exception {
        File audio = File.createTempFile("mushafi-test-", ".mp3");
        audio.deleteOnExit();
        DownloadEntity complete = new DownloadEntity();
        complete.surah = 2;
        complete.state = DownloadEntity.COMPLETED;
        complete.path = audio.getAbsolutePath();

        SurahDownloadIndex index = SurahDownloadIndex.from(Collections.singletonList(complete));

        assertSame(complete, index.items.get(2));
        assertSame(complete, index.completed.get(2));
    }

    @Test
    public void queuedAndRunningRowsKeepRefreshPollingActive() {
        DownloadEntity queued = new DownloadEntity();
        queued.surah = 1;
        queued.state = DownloadEntity.QUEUED;
        DownloadEntity running = new DownloadEntity();
        running.surah = 3;
        running.state = DownloadEntity.RUNNING;

        assertTrue(SurahDownloadIndex.from(Arrays.asList(queued, running)).hasActiveDownloads);
    }
}
