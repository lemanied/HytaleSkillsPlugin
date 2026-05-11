package org.hytalehq.skillsplugin.prestige;

import org.hytalehq.skillsplugin.integration.EconomyBridge;
import org.hytalehq.skillsplugin.milestone.AchievementChecker;
import org.hytalehq.skillsplugin.player.SkillPlayer;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PrestigeService {

    private static final double XP_BONUS_PER_PRESTIGE = 0.10;
    private static final double ABILITY_BONUS_PER_PRESTIGE = 0.05;
    private static final long PRESTIGE_COOLDOWN_MS = 3000;

    private final SkillPlayerManager playerManager;
    private final ConcurrentHashMap<String, Long> prestigeCooldowns = new ConcurrentHashMap<>();
    private AchievementChecker achievementChecker;

    public PrestigeService(@NotNull SkillPlayerManager playerManager) {
        this.playerManager = playerManager;
    }

    public void setAchievementChecker(@NotNull AchievementChecker achievementChecker) {
        this.achievementChecker = achievementChecker;
    }

    @Nullable
    public AchievementChecker getAchievementChecker() {
        return achievementChecker;
    }

    public boolean canPrestige(@NotNull UUID uuid, @NotNull SkillType skillType) {
        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);
        if (player == null) return false;
        Skill skill = player.getSkill(skillType);
        return skill.getLevel() >= Skill.MAX_LEVEL && skill.getPrestige() < Skill.MAX_PRESTIGE;
    }

    public boolean performPrestige(@NotNull UUID uuid, @NotNull SkillType skillType) {
        String key = uuid + ":" + skillType.name();
        long now = System.currentTimeMillis();
        Long lastPrestige = prestigeCooldowns.get(key);
        if (lastPrestige != null && (now - lastPrestige) < PRESTIGE_COOLDOWN_MS) {
            return false;
        }

        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);
        if (player == null) return false;
        Skill skill = player.getSkill(skillType);
        boolean success = skill.prestige();
        if (success) {
            prestigeCooldowns.put(key, now);
            playerManager.savePlayer(player);

            EconomyBridge bridge = EconomyBridge.getInstance();
            if (bridge != null) {
                bridge.notifySkillProgress(player.getUsername());
            }
        }
        return success;
    }

    public double getXPMultiplier(@NotNull Skill skill) {
        int prestige = Math.min(skill.getPrestige(), Skill.MAX_PRESTIGE);
        return 1.0 + (prestige * XP_BONUS_PER_PRESTIGE);
    }

    public double getAbilityMultiplier(@NotNull Skill skill) {
        int prestige = Math.min(skill.getPrestige(), Skill.MAX_PRESTIGE);
        return 1.0 + (prestige * ABILITY_BONUS_PER_PRESTIGE);
    }
}
