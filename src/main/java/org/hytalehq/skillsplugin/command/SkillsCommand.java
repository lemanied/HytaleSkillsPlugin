package org.hytalehq.skillsplugin.command;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.skillsplugin.gui.SkillsMainPage;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.prestige.PrestigeService;
import org.hytalehq.skillsplugin.xp.SkillLevelService;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;

public class SkillsCommand extends AbstractPlayerCommand {

    private final SkillPlayerManager playerManager;
    private final SkillLevelService levelService;
    private final PrestigeService prestigeService;

    public SkillsCommand(@NotNull SkillPlayerManager playerManager,
                          @NotNull SkillLevelService levelService,
                          @NotNull PrestigeService prestigeService) {
        super("skills", "Open the skills menu");
        addAliases("skill", "sk");
        this.playerManager = playerManager;
        this.levelService = levelService;
        this.prestigeService = prestigeService;
    }

    @Override
    public boolean canGeneratePermission() {
        return false;
    }

    @Override
    protected void execute(@Nonnull CommandContext context,
                           @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> playerRef,
                           @Nonnull PlayerRef playerRefHandle,
                           @Nonnull World world) {
        SkillsMainPage.open(playerRefHandle, store, playerManager, levelService, prestigeService);
    }
}
