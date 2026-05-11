package org.hytalehq.skillsplugin.listener;

import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.system.SkillsDamageBoostSystem;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.logging.Level;

public class SkillConnectionListener {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final SkillPlayerManager playerManager;

    public SkillConnectionListener(@NotNull SkillPlayerManager playerManager) {
        this.playerManager = playerManager;
    }

    public void onPlayerConnect(@NotNull UUID uuid, @NotNull String username) {
        LOGGER.atInfo().log("Loading skill data for " + username + " (" + uuid + ")");

        playerManager.loadOrCreatePlayer(uuid, username).thenAccept(player -> {
            LOGGER.atInfo().log("Loaded skill data for " + username);
        }).exceptionally(e -> {
            LOGGER.at(Level.WARNING).withCause(e)
                    .log("Failed to load skill data for " + username);
            return null;
        });
    }

    public void onPlayerDisconnect(@NotNull UUID uuid) {
        LOGGER.atInfo().log("Player disconnecting: " + uuid);

        playerManager.getPlayer(uuid).ifPresent(player -> {
            playerManager.savePlayer(player).thenRun(() -> {
                LOGGER.atInfo().log("Saved skill data for " + player.getUsername());
                playerManager.unloadPlayer(uuid);
                SkillsDamageBoostSystem.clearBuffs(uuid);
            }).exceptionally(e -> {
                LOGGER.at(Level.WARNING).withCause(e)
                        .log("Failed to save skill data for " + player.getUsername());
                playerManager.unloadPlayer(uuid);
                SkillsDamageBoostSystem.clearBuffs(uuid);
                return null;
            });
        });
    }
}
