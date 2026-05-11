package org.hytalehq.skillsplugin;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import org.hytalehq.skillsplugin.command.*;
import org.hytalehq.skillsplugin.config.SkillsConfig;
import org.hytalehq.skillsplugin.milestone.AchievementChecker;
import org.hytalehq.skillsplugin.listener.SkillConnectionListener;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.storage.SkillJsonStorage;
import org.hytalehq.skillsplugin.storage.SkillStorage;
import org.hytalehq.skillsplugin.quest.QuestService;
import org.hytalehq.skillsplugin.system.BlockBreakSkillSystem;
import org.hytalehq.skillsplugin.system.BlockPlaceSkillSystem;
import org.hytalehq.skillsplugin.system.PlacedBlockTracker;
import org.hytalehq.skillsplugin.system.CraftingSkillSystem;
import org.hytalehq.skillsplugin.system.EntityKillSkillSystem;
import org.hytalehq.skillsplugin.system.SkillsDamageBoostSystem;
import org.hytalehq.skillsplugin.integration.EconomyBridge;
import org.hytalehq.skillsplugin.prestige.PrestigeService;
import org.hytalehq.skillsplugin.xp.SkillLevelService;
import org.hytalehq.skillsplugin.xp.SkillXPService;

public class SkillsPlugin extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static SkillsPlugin instance;

    private SkillsConfig config;
    private SkillStorage storage;
    private SkillLevelService levelService;
    private SkillPlayerManager playerManager;
    private SkillXPService xpService;
    private PrestigeService prestigeService;
    private PlacedBlockTracker blockTracker;
    private SkillConnectionListener connectionListener;

    public SkillsPlugin(JavaPluginInit init) {
        super(init);
        instance = this;
    }

    public static SkillsPlugin getInstance() {
        return instance;
    }

    public SkillPlayerManager getPlayerManager() {
        return playerManager;
    }

    @Override
    protected void setup() {
        LOGGER.atInfo().log("Setting up Skills plugin...");

        config = new SkillsConfig();

        storage = new SkillJsonStorage(getDataDirectory().toFile());
        try {
            storage.initialize();
        } catch (SkillStorage.StorageException e) {
            LOGGER.atWarning().withCause(e).log("Failed to initialize storage");
            return;
        }

        levelService = new SkillLevelService();
        playerManager = new SkillPlayerManager(storage);
        prestigeService = new PrestigeService(playerManager);
        xpService = new SkillXPService(playerManager, levelService, prestigeService);
        QuestService questService = new QuestService(playerManager, xpService);

        AchievementChecker achievementChecker = new AchievementChecker(playerManager);
        xpService.setAchievementChecker(achievementChecker);
        questService.setAchievementChecker(achievementChecker);
        prestigeService.setAchievementChecker(achievementChecker);

        blockTracker = new PlacedBlockTracker(getDataDirectory().toFile());
        blockTracker.initialize();

        connectionListener = new SkillConnectionListener(playerManager);

        getEventRegistry().register(PlayerConnectEvent.class, event -> {
            connectionListener.onPlayerConnect(
                    event.getPlayerRef().getUuid(),
                    event.getPlayerRef().getUsername()
            );
        });

        getEventRegistry().register(PlayerDisconnectEvent.class, event -> {
            connectionListener.onPlayerDisconnect(event.getPlayerRef().getUuid());
        });

        getEntityStoreRegistry().registerSystem(new BlockBreakSkillSystem(xpService, config, blockTracker, questService));
        getEntityStoreRegistry().registerSystem(new BlockPlaceSkillSystem(blockTracker));
        getEntityStoreRegistry().registerSystem(new EntityKillSkillSystem(xpService, config, questService));
        getEntityStoreRegistry().registerSystem(new SkillsDamageBoostSystem());

        CraftingSkillSystem craftingSystem = new CraftingSkillSystem(xpService, config, questService);
        craftingSystem.register();

        EconomyBridge.initialize();

        LOGGER.atInfo().log("Skills plugin setup complete.");
    }

    @Override
    protected void start() {
        LOGGER.atInfo().log("Starting Skills plugin...");

        getCommandRegistry().registerCommand(new SkillsCommand(playerManager, levelService, prestigeService));
        getCommandRegistry().registerCommand(new SkillsLevelCommand(playerManager, levelService));
        getCommandRegistry().registerCommand(new SkillsAddXPCommand(xpService));
        getCommandRegistry().registerCommand(new SkillsTopCommand(playerManager));
        getCommandRegistry().registerCommand(new SkillsListCommand());
        getCommandRegistry().registerCommand(new SkillsAbilitiesCommand(playerManager));

        LOGGER.atInfo().log("Skills plugin started! 8 skills, 16 abilities, 50 levels, 10 prestige tiers.");
    }

    @Override
    protected void shutdown() {
        LOGGER.atInfo().log("Shutting down Skills plugin...");

        if (playerManager != null) {
            playerManager.saveAll().join();
        }

        if (blockTracker != null) {
            blockTracker.shutdown();
        }

        if (storage != null) {
            storage.shutdown();
        }

        LOGGER.atInfo().log("Skills plugin shut down.");
    }
}
