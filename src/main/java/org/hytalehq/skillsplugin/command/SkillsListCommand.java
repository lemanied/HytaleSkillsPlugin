package org.hytalehq.skillsplugin.command;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import org.hytalehq.skillsplugin.skill.SkillType;

import java.awt.Color;
import java.util.concurrent.CompletableFuture;

public class SkillsListCommand extends AbstractAsyncCommand {

    public SkillsListCommand() {
        super("skillslist", "List all available skills");
    }

    @Override
    public boolean canGeneratePermission() {
        return false;
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        context.sendMessage(Message.join(
                Message.raw("--- ").color(new Color(170, 170, 170)),
                Message.raw("Skills").color(new Color(255, 215, 0)).bold(true),
                Message.raw(" ---").color(new Color(170, 170, 170))
        ));

        for (SkillType skill : SkillType.values()) {
            context.sendMessage(Message.join(
                    Message.raw(" - ").color(new Color(170, 170, 170)),
                    Message.raw(skill.getDisplayName()).color(new Color(255, 255, 85)).bold(true),
                    Message.raw(": ").color(new Color(170, 170, 170)),
                    Message.raw(skill.getDescription()).color(new Color(255, 255, 255))
            ));
        }

        context.sendMessage(Message.raw("Use /skilllevel <skill> to view your progress.")
                .color(new Color(170, 170, 170)));

        return CompletableFuture.completedFuture(null);
    }
}
