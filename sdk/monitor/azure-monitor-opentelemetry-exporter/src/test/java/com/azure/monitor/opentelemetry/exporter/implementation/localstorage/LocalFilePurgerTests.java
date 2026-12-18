// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.monitor.opentelemetry.exporter.implementation.localstorage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Collections.singletonList;
import static org.assertj.core.api.Assertions.assertThat;

public class LocalFilePurgerTests {

    @TempDir
    File tempFolder;

    @Test
    public void testPurgedExpiredFiles() throws Exception {
        String text = "hello world";
        LocalFileCache cache = new LocalFileCache(tempFolder);
        LocalFileWriter writer = new LocalFileWriter(50, cache, tempFolder, null, false);

        // persist 100 files to disk
        for (int i = 0; i < 100; i++) {
            writer.writeToDisk(
                "InstrumentationKey=00000000-0000-0000-0000-0FEEDDADBEE;IngestionEndpoint=http://foo.bar/",
                singletonList(ByteBuffer.wrap(text.getBytes(UTF_8))), "original error message");
        }

        // .trn file names embed System.currentTimeMillis() at write time, so no file is newer than this.
        long writesCompletedAtMillis = System.currentTimeMillis();

        List<File> files = FileUtil.listTrnFiles(tempFolder);
        assertThat(files.size()).isEqualTo(100);

        // The purge pass is invoked directly instead of waiting a fixed time for the background schedule, which made
        // the assertion race the purger thread on loaded agents. A one-hour purge interval delays the first scheduled
        // run by 60 seconds, so it cannot interfere with the direct calls.
        long purgeIntervalSeconds = TimeUnit.HOURS.toSeconds(1);

        LocalFilePurger retainingPurger
            = new LocalFilePurger(tempFolder, TimeUnit.HOURS.toSeconds(1), purgeIntervalSeconds, false);
        try {
            retainingPurger.run();
        } finally {
            retainingPurger.shutdown();
        }
        assertThat(FileUtil.listTrnFiles(tempFolder)).hasSize(100);

        // Files are expired once their timestamp is more than one second before the current wall-clock time.
        while (System.currentTimeMillis() <= writesCompletedAtMillis + 1000) {
            Thread.sleep(50);
        }

        LocalFilePurger expiringPurger = new LocalFilePurger(tempFolder, 1L, purgeIntervalSeconds, false);
        try {
            expiringPurger.run();
        } finally {
            expiringPurger.shutdown();
        }
        assertThat(FileUtil.listTrnFiles(tempFolder)).isEmpty();
    }

    @Test
    public void testScheduledPurgeDeletesExpiredFiles() throws Exception {
        // Timestamps an hour in the past are expired regardless of when the scheduled pass runs.
        long expiredTimestamp = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(1);
        for (int i = 0; i < 10; i++) {
            assertThat(new File(tempFolder, expiredTimestamp + "-" + i + ".trn").createNewFile()).isTrue();
        }

        LocalFilePurger purger = new LocalFilePurger(tempFolder, TimeUnit.MINUTES.toSeconds(1), 1L, false);
        try {
            // Wait for the observable result of the background pass rather than asserting after a fixed delay.
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
            while (!FileUtil.listTrnFiles(tempFolder).isEmpty() && System.nanoTime() < deadline) {
                Thread.sleep(50);
            }
        } finally {
            purger.shutdown();
        }

        assertThat(FileUtil.listTrnFiles(tempFolder)).isEmpty();
    }
}
