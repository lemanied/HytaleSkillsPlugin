package org.hytalehq.skillsplugin.milestone;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.Message;
import org.hytalehq.skillsplugin.player.SkillPlayer;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.xp.SkillXPService;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;
import java.util.Map;
import java.util.UUID;

public class AchievementChecker {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final SkillPlayerManager playerManager;

    public AchievementChecker(@NotNull SkillPlayerManager playerManager) {
        this.playerManager = playerManager;
    }

    public void checkAll(@NotNull UUID uuid, @Nullable SkillXPService.MessageCallback msgCallback) {
        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);
        if (player == null) return;

        Map<SkillType, Skill> skills = player.getAllSkills();
        long bits = player.getAchievementBits();
        boolean changed = false;

        for (AchievementDef def : AchievementDef.values()) {
            long mask = 1L << def.getBit();

            if ((bits & mask) != 0) continue;

            if (def.isUnlocked(skills)) {
                bits |= mask;
                changed = true;

                LOGGER.atInfo().log("Milestone unlocked: " + player.getUsername() +
                        " - " + def.getDisplayName());

                if (msgCallback != null) {
                    Message msg = Message.join(
                            Message.raw("MILESTONE UNLOCKED! ").color(new Color(255, 215, 0)).bold(true),
                            Message.raw(def.getDisplayName()).color(new Color(255, 165, 0)).bold(true),
                            Message.raw(" - ").color(new Color(170, 170, 170)),
                            Message.raw(def.getDescription()).color(new Color(200, 200, 200))
                    );
                    msgCallback.sendMessage(msg);
                }
            }
        }

        if (changed) {
            player.setAchievementBits(bits);
            playerManager.savePlayer(player);
        }
    }
}
