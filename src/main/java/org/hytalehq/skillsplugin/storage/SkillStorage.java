package org.hytalehq.skillsplugin.storage;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface SkillStorage {

    void initialize() throws StorageException;

    void shutdown();

    boolean isConnected();

    @NotNull
    CompletableFuture<Optional<SkillPlayerData>> loadPlayer(@NotNull UUID uuid);

    @NotNull
    CompletableFuture<Void> savePlayer(@NotNull SkillPlayerData data);

    @NotNull
    CompletableFuture<Boolean> playerExists(@NotNull UUID uuid);

    @NotNull
    CompletableFuture<List<SkillPlayerData>> getTopPlayersBySkill(@NotNull String skillName, int limit);

    class StorageException extends Exception {
        public StorageException(String message) {
            super(message);
        }

        public StorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
