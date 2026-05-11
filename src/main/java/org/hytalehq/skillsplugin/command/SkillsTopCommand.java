package org.hytalehq.skillsplugin.command;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.skillsplugin.gui.SkillLeaderboardPage;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import java.awt.Color;

public class SkillsTopCommand extends AbstractPlayerCommand {

    private final SkillPlayerManager playerManager;
    private final RequiredArg<String> skillArg;

    public SkillsTopCommand(@NotNull SkillPlayerManager playerManager) {
        super("skillstop", "View the leaderboard for a skill");
        this.playerManager = playerManager;
        this.skillArg = withRequiredArg("skill", "The skill name", ArgTypes.STRING);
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

        String skillName = context.get(skillArg);
        SkillType skillType = SkillType.fromName(skillName);
        if (skillType == null) {
            context.sendMessage(Message.raw("Unknown skill: " + skillName + ". Use /skillslist to see all skills.")
                    .color(new Color(255, 85, 85)));
            return;
        }

        SkillLeaderboardPage.open(playerRefHandle, store, playerManager, skillType);
    }
}
