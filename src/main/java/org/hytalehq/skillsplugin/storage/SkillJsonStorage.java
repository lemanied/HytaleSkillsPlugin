package org.hytalehq.skillsplugin.storage;

import com.google.gson.*;
import com.hypixel.hytale.logger.HytaleLogger;
import org.jetbrains.annotations.NotNull;

import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class SkillJsonStorage implements SkillStorage {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final File dataFolder;
    private final File playersFolder;
    private final Gson gson;
    private final Map<UUID, SkillPlayerData> playerCache;
    private final ConcurrentHashMap<UUID, Object> saveLocks;
    private boolean connected;

    public SkillJsonStorage(@NotNull File dataFolder) {
        this.dataFolder = dataFolder;
        this.playersFolder = new File(dataFolder, "players");
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeAdapter(SkillPlayerData.class, new SkillPlayerDataDeserializer())
                .create();
        this.playerCache = new ConcurrentHashMap<>();
        this.saveLocks = new ConcurrentHashMap<>();
        this.connected = false;
    }

    @Override
    public void initialize() throws StorageException {
        LOGGER.atInfo().log("Initializing Skills JSON storage at: " + dataFolder.getAbsolutePath());

        if (!dataFolder.exists() && !dataFolder.mkdirs()) {
            throw new StorageException("Failed to create data folder: " + dataFolder);
        }
        if (!playersFolder.exists() && !playersFolder.mkdirs()) {
            throw new StorageException("Failed to create players folder: " + playersFolder);
        }

        connected = true;
        LOGGER.atInfo().log("Skills JSON storage initialized successfully");
    }

    @Override
    public void shutdown() {
        LOGGER.atInfo().log("Shutting down Skills JSON storage...");

        playerCache.values().forEach(data -> {
            try {
                savePlayerSync(data);
            } catch (Exception e) {
                LOGGER.at(Level.WARNING).log("Failed to save skill data on shutdown: " + data.uuid(), e);
            }
        });

        playerCache.clear();
        connected = false;
        LOGGER.atInfo().log("Skills JSON storage shutdown complete");
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    @NotNull
    @Override
    public CompletableFuture<Optional<SkillPlayerData>> loadPlayer(@NotNull UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                SkillPlayerData cached = playerCache.get(uuid);
                if (cached != null) {
                    return Optional.of(cached);
                }

                File file = new File(playersFolder, uuid.toString() + ".json");
                if (!file.exists()) {
                    return Optional.empty();
                }

                try (Reader reader = new FileReader(file)) {
                    SkillPlayerData data = gson.fromJson(reader, SkillPlayerData.class);
                    if (data != null) {
                        playerCache.put(uuid, data);
                        return Optional.of(data);
                    }
                }
                return Optional.empty();
            } catch (Exception e) {
                LOGGER.at(Level.WARNING).log("Failed to load skill data for " + uuid, e);
                return Optional.empty();
            }
        });
    }

    @NotNull
    @Override
    public CompletableFuture<Void> savePlayer(@NotNull SkillPlayerData data) {
        return CompletableFuture.runAsync(() -> {
            Object lock = saveLocks.computeIfAbsent(data.uuid(), k -> new Object());
            synchronized (lock) {
                try {
                    savePlayerSync(data);
                    playerCache.put(data.uuid(), data);
                } catch (Exception e) {
                    LOGGER.at(Level.WARNING).log("Failed to save skill data for " + data.uuid(), e);
                }
            }
        });
    }

    private void savePlayerSync(@NotNull SkillPlayerData data) throws IOException {
        File file = new File(playersFolder, data.uuid().toString() + ".json");
        File tmpFile = new File(playersFolder, data.uuid().toString() + ".json.tmp");
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (Writer writer = new FileWriter(tmpFile)) {
            gson.toJson(data, writer);
        }
        if (!tmpFile.renameTo(file)) {
            if (file.exists()) file.delete();
            if (!tmpFile.renameTo(file)) {
                throw new IOException("Failed to rename temp file to " + file);
            }
        }
    }

    @NotNull
    @Override
    public CompletableFuture<Boolean> playerExists(@NotNull UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            if (playerCache.containsKey(uuid)) {
                return true;
            }
            File file = new File(playersFolder, uuid.toString() + ".json");
            return file.exists();
        });
    }

    @NotNull
    @Override
    public CompletableFuture<List<SkillPlayerData>> getTopPlayersBySkill(@NotNull String skillName, int limit) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                List<SkillPlayerData> allPlayers = loadAllPlayers();
                allPlayers.sort((a, b) -> {
                    int prestigeCompare = Integer.compare(getSkillPrestige(b, skillName), getSkillPrestige(a, skillName));
                    if (prestigeCompare != 0) return prestigeCompare;
                    int levelCompare = Integer.compare(getSkillLevel(b, skillName), getSkillLevel(a, skillName));
                    if (levelCompare != 0) return levelCompare;
                    return Long.compare(getSkillTotalXP(b, skillName), getSkillTotalXP(a, skillName));
                });
                return allPlayers.subList(0, Math.min(limit, allPlayers.size()));
            } catch (Exception e) {
                LOGGER.at(Level.WARNING).log("Failed to load top players for skill " + skillName, e);
                return Collections.emptyList();
            }
        });
    }

    @NotNull
    private List<SkillPlayerData> loadAllPlayers() {
        List<SkillPlayerData> players = new ArrayList<>();
        File[] files = playersFolder.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null) return players;

        for (File file : files) {
            try (Reader reader = new FileReader(file)) {
                SkillPlayerData data = gson.fromJson(reader, SkillPlayerData.class);
                if (data != null) {
                    players.add(data);
                }
            } catch (Exception e) {
                LOGGER.at(Level.WARNING).log("Failed to load player file: " + file.getName(), e);
            }
        }
        return players;
    }

    private int getSkillLevel(@NotNull SkillPlayerData data, @NotNull String skillName) {
        return switch (skillName.toLowerCase()) {
            case "farmer" -> data.farmerLevel();
            case "lumberjack" -> data.lumberjackLevel();
            case "hunter" -> data.hunterLevel();
            case "miner" -> data.minerLevel();
            case "alchemist" -> data.alchemistLevel();
            case "crafter" -> data.crafterLevel();
            case "blacksmith" -> data.blacksmithLevel();
            case "slayer" -> data.slayerLevel();
            default -> 0;
        };
    }

    private long getSkillTotalXP(@NotNull SkillPlayerData data, @NotNull String skillName) {
        return switch (skillName.toLowerCase()) {
            case "farmer" -> data.farmerTotalXP();
            case "lumberjack" -> data.lumberjackTotalXP();
            case "hunter" -> data.hunterTotalXP();
            case "miner" -> data.minerTotalXP();
            case "alchemist" -> data.alchemistTotalXP();
            case "crafter" -> data.crafterTotalXP();
            case "blacksmith" -> data.blacksmithTotalXP();
            case "slayer" -> data.slayerTotalXP();
            default -> 0L;
        };
    }

    private int getSkillPrestige(@NotNull SkillPlayerData data, @NotNull String skillName) {
        return switch (skillName.toLowerCase()) {
            case "farmer" -> data.farmerPrestige();
            case "lumberjack" -> data.lumberjackPrestige();
            case "hunter" -> data.hunterPrestige();
            case "miner" -> data.minerPrestige();
            case "alchemist" -> data.alchemistPrestige();
            case "crafter" -> data.crafterPrestige();
            case "blacksmith" -> data.blacksmithPrestige();
            case "slayer" -> data.slayerPrestige();
            default -> 0;
        };
    }

    private static class SkillPlayerDataDeserializer implements JsonDeserializer<SkillPlayerData> {

        @Override
        public SkillPlayerData deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                throws JsonParseException {

            if (!json.isJsonObject()) {
                throw new JsonParseException("Expected JSON object for SkillPlayerData");
            }

            JsonObject obj = json.getAsJsonObject();

            UUID uuid = UUID.fromString(obj.get("uuid").getAsString());
            String username = obj.get("username").getAsString();
            long lastSeen = obj.has("lastSeen") ? obj.get("lastSeen").getAsLong() : System.currentTimeMillis();
            long achievementBits = getLong(obj, "achievementBits", 0L);

            return new SkillPlayerData(
                    uuid, username, lastSeen, achievementBits,
                    getInt(obj, "farmerLevel", 1), getInt(obj, "farmerXP", 0), getLong(obj, "farmerTotalXP", 0), getInt(obj, "farmerPrestige", 0),
                    getInt(obj, "farmerActions", 0), getInt(obj, "farmerQuestTier", 0),
                    getInt(obj, "lumberjackLevel", 1), getInt(obj, "lumberjackXP", 0), getLong(obj, "lumberjackTotalXP", 0), getInt(obj, "lumberjackPrestige", 0),
                    getInt(obj, "lumberjackActions", 0), getInt(obj, "lumberjackQuestTier", 0),
                    getInt(obj, "hunterLevel", 1), getInt(obj, "hunterXP", 0), getLong(obj, "hunterTotalXP", 0), getInt(obj, "hunterPrestige", 0),
                    getInt(obj, "hunterActions", 0), getInt(obj, "hunterQuestTier", 0),
                    getInt(obj, "minerLevel", 1), getInt(obj, "minerXP", 0), getLong(obj, "minerTotalXP", 0), getInt(obj, "minerPrestige", 0),
                    getInt(obj, "minerActions", 0), getInt(obj, "minerQuestTier", 0),
                    getInt(obj, "alchemistLevel", 1), getInt(obj, "alchemistXP", 0), getLong(obj, "alchemistTotalXP", 0), getInt(obj, "alchemistPrestige", 0),
                    getInt(obj, "alchemistActions", 0), getInt(obj, "alchemistQuestTier", 0),
                    getInt(obj, "crafterLevel", 1), getInt(obj, "crafterXP", 0), getLong(obj, "crafterTotalXP", 0), getInt(obj, "crafterPrestige", 0),
                    getInt(obj, "crafterActions", 0), getInt(obj, "crafterQuestTier", 0),
                    getInt(obj, "blacksmithLevel", 1), getInt(obj, "blacksmithXP", 0), getLong(obj, "blacksmithTotalXP", 0), getInt(obj, "blacksmithPrestige", 0),
                    getInt(obj, "blacksmithActions", 0), getInt(obj, "blacksmithQuestTier", 0),
                    getInt(obj, "slayerLevel", 1), getInt(obj, "slayerXP", 0), getLong(obj, "slayerTotalXP", 0), getInt(obj, "slayerPrestige", 0),
                    getInt(obj, "slayerActions", 0), getInt(obj, "slayerQuestTier", 0)
            );
        }

        private static int getInt(JsonObject obj, String key, int defaultValue) {
            return obj.has(key) ? obj.get(key).getAsInt() : defaultValue;
        }

        private static long getLong(JsonObject obj, String key, long defaultValue) {
            return obj.has(key) ? obj.get(key).getAsLong() : defaultValue;
        }
    }
}
