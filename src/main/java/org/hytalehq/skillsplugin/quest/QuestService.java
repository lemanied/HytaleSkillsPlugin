package org.hytalehq.skillsplugin.quest;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.Message;
import org.hytalehq.skillsplugin.integration.EconomyBridge;
import org.hytalehq.skillsplugin.milestone.AchievementChecker;
import org.hytalehq.skillsplugin.player.SkillPlayer;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.xp.SkillXPService;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;
import java.util.UUID;

public class QuestService {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final SkillPlayerManager playerManager;
    private final SkillXPService xpService;
    private AchievementChecker achievementChecker;

    public QuestService(@NotNull SkillPlayerManager playerManager,
                        @NotNull SkillXPService xpService) {
        this.playerManager = playerManager;
        this.xpService = xpService;
    }

    public void setAchievementChecker(@NotNull AchievementChecker achievementChecker) {
        this.achievementChecker = achievementChecker;
    }

    public void recordAction(@NotNull UUID uuid,
                             @NotNull SkillType skillType,
                             @Nullable SkillXPService.MessageCallback msgCallback,
                             @Nullable ItemRewardCallback itemCallback) {

        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);
        if (player == null) return;

        Skill skill = player.getSkill(skillType);
        int currentTier = skill.getQuestTier();

        if (currentTier >= QuestDef.MAX_TIER) return;

        skill.setActionCount(skill.getActionCount() + 1);
        int actions = skill.getActionCount();

        int nextTierIndex = currentTier;
        int required = QuestDef.getRequiredActions(nextTierIndex);

        if (actions >= required) {

            skill.setQuestTier(currentTier + 1);
            int completedTier = currentTier + 1;

            LOGGER.atInfo().log("Quest complete: " + player.getUsername() + " " +
                    skillType.getDisplayName() + " Tier " + completedTier);

            if (msgCallback != null) {
                String description = QuestDef.getDescription(skillType, nextTierIndex);
                Message msg = Message.join(
                        Message.raw("QUEST COMPLETE! ").color(new Color(255, 215, 0)).bold(true),
                        Message.raw(skillType.getDisplayName()).color(new Color(255, 165, 0)),
                        Message.raw(" Tier " + completedTier).color(new Color(255, 215, 0)),
                        Message.raw(" - " + description).color(new Color(200, 200, 200))
                );
                msgCallback.sendMessage(msg);
            }

            int xpReward = QuestDef.getXPReward(nextTierIndex);
            if (msgCallback != null) {
                Message xpMsg = Message.join(
                        Message.raw("  Quest Reward: ").color(new Color(85, 255, 85)),
                        Message.raw("+" + xpReward + " " + skillType.getDisplayName() + " XP")
                                .color(new Color(255, 255, 85)).bold(true)
                );
                msgCallback.sendMessage(xpMsg);
            }
            xpService.awardXP(uuid, skillType, xpReward, null);

            if (itemCallback != null) {
                String itemId = QuestDef.getItemReward(skillType);
                int quantity = QuestDef.getItemQuantity(nextTierIndex);
                itemCallback.giveItem(itemId, quantity);

                if (msgCallback != null) {
                    Message itemMsg = Message.join(
                            Message.raw("  Item Reward: ").color(new Color(85, 255, 255)),
                            Message.raw(quantity + "x " + itemId).color(new Color(255, 255, 85)).bold(true)
                    );
                    msgCallback.sendMessage(itemMsg);
                }
            }

            if (achievementChecker != null) {
                achievementChecker.checkAll(uuid, msgCallback);
            }

            EconomyBridge bridge = EconomyBridge.getInstance();
            if (bridge != null) {
                bridge.notifySkillProgress(player.getUsername());
            }

        }
    }

    @FunctionalInterface
    public interface ItemRewardCallback {
        void giveItem(@NotNull String itemId, int quantity);
    }
}
