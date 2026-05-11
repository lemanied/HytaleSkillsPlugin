package org.hytalehq.skillsplugin.command;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import org.hytalehq.skillsplugin.player.SkillPlayer;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.skill.ability.AbilityDef;
import org.hytalehq.skillsplugin.skill.ability.AbilityRegistry;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class SkillsAbilitiesCommand extends AbstractAsyncCommand {

    private final SkillPlayerManager playerManager;

    public SkillsAbilitiesCommand(@NotNull SkillPlayerManager playerManager) {
        super("skillsabilities", "Show your unlocked abilities");
        this.playerManager = playerManager;
    }

    @Override
    public boolean canGeneratePermission() {
        return false;
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        if (!context.isPlayer()) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        UUID uuid = context.sender().getUuid();
        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);
        if (player == null) {
            context.sendMessage(Message.raw("Your skill data is not loaded yet.").color(new Color(255, 85, 85)));
            return CompletableFuture.completedFuture(null);
        }

        context.sendMessage(Message.join(
                Message.raw("--- ").color(new Color(170, 170, 170)),
                Message.raw("Your Abilities").color(new Color(170, 0, 170)).bold(true),
                Message.raw(" ---").color(new Color(170, 170, 170))
        ));

        boolean hasAny = false;

        for (SkillType skillType : SkillType.values()) {
            Skill skill = player.getSkill(skillType);
            List<AbilityDef> abilities = AbilityRegistry.getAbilitiesForSkill(skillType);

            for (AbilityDef ability : abilities) {
                if (skill.getLevel() >= ability.getUnlockLevel()) {
                    hasAny = true;
                    double value = ability.getValueAtLevel(skill.getLevel());
                    context.sendMessage(Message.join(
                            Message.raw(" [").color(new Color(170, 170, 170)),
                            Message.raw(skillType.getDisplayName()).color(new Color(255, 165, 0)),
                            Message.raw("] ").color(new Color(170, 170, 170)),
                            Message.raw(ability.getDisplayName()).color(new Color(255, 85, 255)).bold(true),
                            Message.raw(" - ").color(new Color(170, 170, 170)),
                            Message.raw(ability.getDescription()).color(new Color(255, 255, 255)),
                            Message.raw(" (Value: " + String.format("%.1f", value) + ")").color(new Color(85, 255, 255))
                    ));
                } else {
                    context.sendMessage(Message.join(
                            Message.raw(" [").color(new Color(170, 170, 170)),
                            Message.raw(skillType.getDisplayName()).color(new Color(255, 165, 0)),
                            Message.raw("] ").color(new Color(170, 170, 170)),
                            Message.raw(ability.getDisplayName()).color(new Color(85, 85, 85)),
                            Message.raw(" - Locked (Level " + ability.getUnlockLevel() + ")").color(new Color(85, 85, 85))
                    ));
                }
            }
        }

        if (!hasAny) {
            context.sendMessage(Message.raw("No abilities unlocked yet. Keep leveling!")
                    .color(new Color(170, 170, 170)));
        }

        return CompletableFuture.completedFuture(null);
    }
}
