package org.hytalehq.skillsplugin.xp;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.Message;
import org.hytalehq.skillsplugin.player.SkillPlayer;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.skill.ability.AbilityDef;
import org.hytalehq.skillsplugin.skill.ability.AbilityRegistry;
import org.hytalehq.skillsplugin.skill.ability.AbilityResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import org.hytalehq.skillsplugin.integration.EconomyBridge;
import org.hytalehq.skillsplugin.milestone.AchievementChecker;
import org.hytalehq.skillsplugin.prestige.PrestigeService;

import java.awt.Color;
import java.util.List;
import java.util.UUID;

public class SkillXPService {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final SkillPlayerManager playerManager;
    private final SkillLevelService levelService;
    private final PrestigeService prestigeService;
    private AchievementChecker achievementChecker;

    public SkillXPService(@NotNull SkillPlayerManager playerManager,
                          @NotNull SkillLevelService levelService,
                          @NotNull PrestigeService prestigeService) {
        this.playerManager = playerManager;
        this.levelService = levelService;
        this.prestigeService = prestigeService;
    }

    public void setAchievementChecker(@NotNull AchievementChecker achievementChecker) {
        this.achievementChecker = achievementChecker;
    }

    public void awardXP(@NotNull UUID uuid,
                        @NotNull SkillType skillType,
                        int amount,
                        @Nullable MessageCallback messageCallback) {

        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);
        if (player == null) return;

        Skill skill = player.getSkill(skillType);
        int oldLevel = skill.getLevel();

        double xpMultiplier = prestigeService.getXPMultiplier(skill);
        int adjustedAmount = (int) Math.round(amount * xpMultiplier);

        boolean leveledUp = skill.addXP(adjustedAmount, levelService);
        int newLevel = skill.getLevel();

        if (messageCallback != null) {
            if (skill.getPrestige() > 0) {
                Message xpMessage = Message.join(
                        Message.raw("+").color(new Color(85, 255, 85)),
                        Message.raw(String.valueOf(adjustedAmount)).color(new Color(255, 255, 85)),
                        Message.raw(" " + skillType.getDisplayName() + " XP").color(new Color(85, 255, 85)),
                        Message.raw(String.format(" (%.1fx)", xpMultiplier)).color(new Color(255, 215, 0))
                );
                messageCallback.sendMessage(xpMessage);
            } else {
                Message xpMessage = Message.join(
                        Message.raw("+").color(new Color(85, 255, 85)),
                        Message.raw(String.valueOf(adjustedAmount)).color(new Color(255, 255, 85)),
                        Message.raw(" " + skillType.getDisplayName() + " XP").color(new Color(85, 255, 85))
                );
                messageCallback.sendMessage(xpMessage);
            }
        }

        if (leveledUp && messageCallback != null) {
            Message levelUpMsg = Message.join(
                    Message.raw("LEVEL UP! ").color(new Color(255, 215, 0)).bold(true),
                    Message.raw(skillType.getDisplayName()).color(new Color(255, 165, 0)),
                    Message.raw(" is now level ").color(new Color(255, 215, 0)),
                    Message.raw(String.valueOf(newLevel)).color(new Color(255, 255, 85)).bold(true)
            );
            messageCallback.sendMessage(levelUpMsg);

            checkAbilityUnlocks(skillType, oldLevel, newLevel, messageCallback);

            if (newLevel >= Skill.MAX_LEVEL && skill.getPrestige() < Skill.MAX_PRESTIGE) {
                Message prestigeMsg = Message.join(
                        Message.raw("PRESTIGE AVAILABLE! ").color(new Color(255, 215, 0)).bold(true),
                        Message.raw(skillType.getDisplayName()).color(new Color(255, 165, 0)),
                        Message.raw(" can be prestiged! Use /skills to open the Prestige tab.").color(new Color(255, 215, 0))
                );
                messageCallback.sendMessage(prestigeMsg);
            }

            if (achievementChecker != null) {
                achievementChecker.checkAll(uuid, messageCallback);
            }
        }

        LOGGER.atInfo().log("XP awarded: " + player.getUsername() + " +" + adjustedAmount + " " +
                skillType.getDisplayName() + " (Level " + newLevel + ")");

        playerManager.savePlayer(player);

        EconomyBridge bridge = EconomyBridge.getInstance();
        if (bridge != null) {
            bridge.notifySkillProgress(player.getUsername());
        }
    }

    @NotNull
    public AbilityResult checkAbility(@NotNull UUID uuid, @NotNull String abilityId) {
        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);
        if (player == null) return AbilityResult.NOT_TRIGGERED;

        AbilityDef ability = AbilityRegistry.getAbility(abilityId);
        if (ability == null) return AbilityResult.NOT_TRIGGERED;

        Skill skill = player.getSkill(ability.getSkillType());
        String pityKey = uuid.toString() + ":" + abilityId;
        double abilityMultiplier = prestigeService.getAbilityMultiplier(skill);
        return AbilityRegistry.rollChanceWithMultiplier(ability, skill.getLevel(), pityKey, abilityMultiplier);
    }

    public double getAbilityValue(@NotNull UUID uuid, @NotNull String abilityId) {
        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);
        if (player == null) return 0.0;

        AbilityDef ability = AbilityRegistry.getAbility(abilityId);
        if (ability == null) return 0.0;

        Skill skill = player.getSkill(ability.getSkillType());
        double baseValue = ability.getValueAtLevel(skill.getLevel());
        double abilityMultiplier = prestigeService.getAbilityMultiplier(skill);
        return baseValue * abilityMultiplier;
    }

    private void checkAbilityUnlocks(@NotNull SkillType skillType,
                                     int oldLevel, int newLevel,
                                     @NotNull MessageCallback messageCallback) {
        List<AbilityDef> abilities = AbilityRegistry.getAbilitiesForSkill(skillType);
        for (AbilityDef ability : abilities) {
            int unlockLevel = ability.getUnlockLevel();
            if (oldLevel < unlockLevel && newLevel >= unlockLevel) {
                Message unlockMsg = Message.join(
                        Message.raw("NEW ABILITY: ").color(new Color(170, 0, 170)).bold(true),
                        Message.raw(ability.getDisplayName()).color(new Color(255, 85, 255)),
                        Message.raw(" - ").color(new Color(170, 170, 170)),
                        Message.raw(ability.getDescription()).color(new Color(170, 170, 170))
                );
                messageCallback.sendMessage(unlockMsg);
            }
        }
    }

    @FunctionalInterface
    public interface MessageCallback {
        void sendMessage(@NotNull Message message);
    }
}
