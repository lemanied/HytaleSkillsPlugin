package org.hytalehq.skillsplugin.system;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.HytaleServer;
import org.jetbrains.annotations.NotNull;

import java.io.*;
import java.lang.reflect.Type;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.*;

public class PlacedBlockTracker {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final long EXPIRY_MS = 6L * 60 * 60 * 1000;
    private static final long SAVE_INTERVAL_MS = 5L * 60 * 1000;
    private static final long CLEANUP_INTERVAL_MS = 30L * 60 * 1000;

    private final File dataFile;
    private final Gson gson;
    private final ConcurrentHashMap<String, Long> placedBlocks;

    private ScheduledFuture<?> saveTask;
    private ScheduledFuture<?> cleanupTask;

    public PlacedBlockTracker(@NotNull File dataFolder) {
        this.dataFile = new File(dataFolder, "placed_blocks.json");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        this.placedBlocks = new ConcurrentHashMap<>();
    }

    public void initialize() {
        loadSync();
        cleanupExpired();

        saveTask = HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(
                this::saveAsync, SAVE_INTERVAL_MS, SAVE_INTERVAL_MS, TimeUnit.MILLISECONDS);
        cleanupTask = HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(
                this::cleanupExpired, CLEANUP_INTERVAL_MS, CLEANUP_INTERVAL_MS, TimeUnit.MILLISECONDS);

        LOGGER.atInfo().log("PlacedBlockTracker initialized with " + placedBlocks.size() + " tracked blocks");
    }

    public void shutdown() {
        if (saveTask != null) saveTask.cancel(false);
        if (cleanupTask != null) cleanupTask.cancel(false);
        saveSync();
        LOGGER.atInfo().log("PlacedBlockTracker shut down, saved " + placedBlocks.size() + " entries");
    }

    public void trackPlacement(int x, int y, int z) {
        placedBlocks.put(toKey(x, y, z), System.currentTimeMillis());
    }

    public boolean checkAndRemove(int x, int y, int z) {
        return placedBlocks.remove(toKey(x, y, z)) != null;
    }

    public boolean isRecentlyPlaced(int x, int y, int z, long minAgeMs) {
        String key = toKey(x, y, z);
        Long placedAt = placedBlocks.get(key);
        if (placedAt == null) return false;

        long age = System.currentTimeMillis() - placedAt;
        if (age >= minAgeMs) {

            placedBlocks.remove(key);
            return false;
        }

        return true;
    }

    private static String toKey(int x, int y, int z) {
        return x + ":" + y + ":" + z;
    }

    private void cleanupExpired() {
        long cutoff = System.currentTimeMillis() - EXPIRY_MS;
        int removed = 0;
        Iterator<Map.Entry<String, Long>> it = placedBlocks.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue() < cutoff) {
                it.remove();
                removed++;
            }
        }
        if (removed > 0) {
            LOGGER.atInfo().log("PlacedBlockTracker: cleaned up " + removed +
                    " expired entries, " + placedBlocks.size() + " remaining");
        }
    }

    private CompletableFuture<Void> saveAsync() {
        return CompletableFuture.runAsync(this::saveSync);
    }

    private void saveSync() {
        try {
            File parent = dataFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            Type type = new TypeToken<Map<String, Long>>() {}.getType();
            try (Writer writer = new FileWriter(dataFile)) {
                gson.toJson(placedBlocks, type, writer);
            }
        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("PlacedBlockTracker: failed to save data");
        }
    }

    private void loadSync() {
        if (!dataFile.exists()) {
            LOGGER.atInfo().log("PlacedBlockTracker: no existing data file, starting fresh");
            return;
        }
        try (Reader reader = new FileReader(dataFile)) {
            Type type = new TypeToken<Map<String, Long>>() {}.getType();
            Map<String, Long> loaded = gson.fromJson(reader, type);
            if (loaded != null) {
                placedBlocks.putAll(loaded);
                LOGGER.atInfo().log("PlacedBlockTracker: loaded " + placedBlocks.size() + " entries from disk");
            }
        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("PlacedBlockTracker: failed to load data");
        }
    }
}
