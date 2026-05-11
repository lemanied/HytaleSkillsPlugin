package org.hytalehq.skillsplugin.command;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import org.hytalehq.skillsplugin.player.SkillPlayer;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.xp.SkillLevelService;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class SkillsLevelCommand extends AbstractAsyncCommand {

    private final SkillPlayerManager playerManager;
    private final SkillLevelService levelService;
    private final RequiredArg<String> skillArg;

    public SkillsLevelCommand(@NotNull SkillPlayerManager playerManager,
                               @NotNull SkillLevelService levelService) {
        super("skilllevel", "Show your level for a skill");
        this.playerManager = playerManager;
        this.levelService = levelService;
        this.skillArg = withRequiredArg("skill", "The skill name", ArgTypes.STRING);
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
        String skillName = context.get(skillArg);

        SkillType skillType = SkillType.fromName(skillName);
        if (skillType == null) {
            context.sendMessage(Message.raw("Unknown skill: " + skillName + ". Use /skillslist to see all skills.")
                    .color(new Color(255, 85, 85)));
            return CompletableFuture.completedFuture(null);
        }

        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);
        if (player == null) {
            context.sendMessage(Message.raw("Your skill data is not loaded yet.").color(new Color(255, 85, 85)));
            return CompletableFuture.completedFuture(null);
        }

        Skill skill = player.getSkill(skillType);
        int xpNeeded = levelService.getXPForNextLevel(skill.getLevel());
        SkillLevelService.LevelProgress progress = levelService.calculateProgress(skill.getXP(), skill.getLevel());

        context.sendMessage(Message.join(
                Message.raw("--- ").color(new Color(170, 170, 170)),
                Message.raw(skillType.getDisplayName()).color(new Color(255, 215, 0)).bold(true),
                Message.raw(" ---").color(new Color(170, 170, 170))
        ));
        context.sendMessage(Message.join(
                Message.raw("Level: ").color(new Color(170, 170, 170)),
                Message.raw(String.valueOf(skill.getLevel())).color(new Color(255, 255, 85)).bold(true),
                Message.raw(" / " + Skill.MAX_LEVEL).color(new Color(170, 170, 170))
        ));
        context.sendMessage(Message.join(
                Message.raw("XP: ").color(new Color(170, 170, 170)),
                Message.raw(String.valueOf(skill.getXP())).color(new Color(85, 255, 255)),
                Message.raw(" / " + xpNeeded).color(new Color(170, 170, 170))
        ));
        context.sendMessage(Message.join(
                Message.raw("Progress: ").color(new Color(170, 170, 170)),
                Message.raw(String.format("%.1f%%", progress.percentage())).color(new Color(85, 255, 85))
        ));
        context.sendMessage(Message.join(
                Message.raw("Total XP: ").color(new Color(170, 170, 170)),
                Message.raw(String.valueOf(skill.getTotalXP())).color(new Color(255, 165, 0))
        ));

        int prestige = skill.getPrestige();
        if (prestige > 0) {
            context.sendMessage(Message.join(
                    Message.raw("Prestige: ").color(new Color(170, 170, 170)),
                    Message.raw("[P" + prestige + "]").color(new Color(255, 215, 0)).bold(true),
                    Message.raw(" (" + prestige + "/" + Skill.MAX_PRESTIGE + ")").color(new Color(170, 170, 170))
            ));
            context.sendMessage(Message.join(
                    Message.raw("Bonuses: ").color(new Color(170, 170, 170)),
                    Message.raw("+" + (prestige * 10) + "% XP").color(new Color(85, 255, 85)),
                    Message.raw(", ").color(new Color(170, 170, 170)),
                    Message.raw("+" + (prestige * 5) + "% Ability Power").color(new Color(85, 255, 255))
            ));
        }

        return CompletableFuture.completedFuture(null);
    }
}
