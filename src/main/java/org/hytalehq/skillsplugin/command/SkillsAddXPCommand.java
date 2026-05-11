package org.hytalehq.skillsplugin.command;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.xp.SkillXPService;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class SkillsAddXPCommand extends AbstractAsyncCommand {

    private final SkillXPService xpService;
    private final RequiredArg<String> skillArg;
    private final RequiredArg<Integer> amountArg;

    public SkillsAddXPCommand(@NotNull SkillXPService xpService) {
        super("skillsaddxp", "Add XP to a skill (admin)");
        requirePermission("skills.admin");
        this.xpService = xpService;
        this.skillArg = withRequiredArg("skill", "The skill name", ArgTypes.STRING);
        this.amountArg = withRequiredArg("amount", "Amount of XP to add", ArgTypes.INTEGER);
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        if (!context.isPlayer()) {
            context.sendMessage(Message.raw("This command can only be used by players."));
            return CompletableFuture.completedFuture(null);
        }

        UUID uuid = context.sender().getUuid();
        String skillName = context.get(skillArg);
        int amount = context.get(amountArg);

        SkillType skillType = SkillType.fromName(skillName);
        if (skillType == null) {
            context.sendMessage(Message.raw("Unknown skill: " + skillName + ". Use /skillslist to see all skills.")
                    .color(new Color(255, 85, 85)));
            return CompletableFuture.completedFuture(null);
        }

        if (amount <= 0) {
            context.sendMessage(Message.raw("Amount must be positive.").color(new Color(255, 85, 85)));
            return CompletableFuture.completedFuture(null);
        }

        SkillXPService.MessageCallback callback = message -> context.sendMessage(message);
        xpService.awardXP(uuid, skillType, amount, callback);

        context.sendMessage(Message.join(
                Message.raw("Added ").color(new Color(85, 255, 85)),
                Message.raw(String.valueOf(amount)).color(new Color(255, 255, 85)).bold(true),
                Message.raw(" XP to ").color(new Color(85, 255, 85)),
                Message.raw(skillType.getDisplayName()).color(new Color(255, 165, 0)).bold(true)
        ));

        return CompletableFuture.completedFuture(null);
    }
}
