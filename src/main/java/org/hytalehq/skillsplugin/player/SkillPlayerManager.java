package org.hytalehq.skillsplugin.player;

import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.storage.SkillPlayerData;
import org.hytalehq.skillsplugin.storage.SkillStorage;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class SkillPlayerManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final SkillStorage storage;
    private final Map<UUID, SkillPlayer> playerCache;

    public SkillPlayerManager(@NotNull SkillStorage storage) {
        this.storage = storage;
        this.playerCache = new ConcurrentHashMap<>();
    }

    @NotNull
    public Optional<SkillPlayer> getPlayer(@NotNull UUID uuid) {
        return Optional.ofNullable(playerCache.get(uuid));
    }

    @NotNull
    public Optional<SkillPlayer> getPlayerByName(@NotNull String username) {
        return playerCache.values().stream()
                .filter(p -> p.getUsername().equalsIgnoreCase(username))
                .findFirst();
    }

    @NotNull
    public CompletableFuture<SkillPlayer> loadOrCreatePlayer(@NotNull UUID uuid, @NotNull String username) {
        SkillPlayer cached = playerCache.get(uuid);
        if (cached != null) {
            cached.setUsername(username);
            return CompletableFuture.completedFuture(cached);
        }

        return storage.loadPlayer(uuid).thenApply(optionalData -> {
            SkillPlayerData data = optionalData.orElseGet(() -> {
                LOGGER.atInfo().log("Creating new skill data for " + username);
                return SkillPlayerData.createNew(uuid, username);
            });

            SkillPlayer player = new SkillPlayer(data);
            player.setUsername(username);
            playerCache.put(uuid, player);
            return player;
        });
    }

    @NotNull
    public CompletableFuture<Void> savePlayer(@NotNull SkillPlayer player) {
        SkillPlayerData data = player.toData();
        return storage.savePlayer(data);
    }

    @NotNull
    public CompletableFuture<Void> saveAll() {
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (SkillPlayer player : playerCache.values()) {
            futures.add(savePlayer(player));
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    @NotNull
    public List<SkillPlayer> getTopPlayers(@NotNull SkillType skillType, int limit) {
        List<SkillPlayer> sorted = new ArrayList<>(playerCache.values());
        sorted.sort((a, b) -> {
            int prestigeCompare = Integer.compare(
                    b.getSkill(skillType).getPrestige(),
                    a.getSkill(skillType).getPrestige()
            );
            if (prestigeCompare != 0) return prestigeCompare;
            int levelCompare = Integer.compare(
                    b.getSkill(skillType).getLevel(),
                    a.getSkill(skillType).getLevel()
            );
            if (levelCompare != 0) return levelCompare;
            return Long.compare(
                    b.getSkill(skillType).getTotalXP(),
                    a.getSkill(skillType).getTotalXP()
            );
        });
        return sorted.subList(0, Math.min(limit, sorted.size()));
    }

    public void unloadPlayer(@NotNull UUID uuid) {
        playerCache.remove(uuid);
    }
}
