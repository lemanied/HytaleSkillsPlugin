package org.hytalehq.skillsplugin.skill;

import org.hytalehq.skillsplugin.xp.SkillLevelService;
import org.jetbrains.annotations.NotNull;

public class Skill {

    public static final int MAX_LEVEL = 50;
    public static final int MAX_PRESTIGE = 10;

    private final SkillType type;
    private int level;
    private int xp;
    private long totalXP;
    private int prestige;
    private int actionCount;
    private int questTier;

    public Skill(@NotNull SkillType type) {
        this(type, 1, 0, 0L, 0, 0, 0);
    }

    public Skill(@NotNull SkillType type, int level, int xp, long totalXP) {
        this(type, level, xp, totalXP, 0, 0, 0);
    }

    public Skill(@NotNull SkillType type, int level, int xp, long totalXP, int prestige) {
        this(type, level, xp, totalXP, prestige, 0, 0);
    }

    public Skill(@NotNull SkillType type, int level, int xp, long totalXP, int prestige,
                 int actionCount, int questTier) {
        this.type = type;
        this.level = level;
        this.xp = xp;
        this.totalXP = totalXP;
        this.prestige = prestige;
        this.actionCount = actionCount;
        this.questTier = questTier;
    }

    public boolean prestige() {
        if (prestige >= MAX_PRESTIGE || level < MAX_LEVEL) return false;
        prestige++;
        level = 1;
        xp = 0;
        actionCount = 0;
        questTier = 0;
        return true;
    }

    public boolean addXP(int amount, @NotNull SkillLevelService levelService) {
        if (level >= MAX_LEVEL) {
            return false;
        }

        xp += amount;
        totalXP += amount;
        boolean leveledUp = false;

        while (xp >= levelService.getXPForNextLevel(level) && level < MAX_LEVEL) {
            xp -= levelService.getXPForNextLevel(level);
            level++;
            leveledUp = true;
        }

        if (level >= MAX_LEVEL) {
            xp = 0;
        }

        return leveledUp;
    }

    @NotNull public SkillType getType() { return type; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public int getXP() { return xp; }
    public void setXP(int xp) { this.xp = xp; }
    public long getTotalXP() { return totalXP; }
    public void setTotalXP(long totalXP) { this.totalXP = totalXP; }
    public int getPrestige() { return prestige; }
    public void setPrestige(int prestige) { this.prestige = prestige; }
    public int getActionCount() { return actionCount; }
    public void setActionCount(int actionCount) { this.actionCount = actionCount; }
    public int getQuestTier() { return questTier; }
    public void setQuestTier(int questTier) { this.questTier = questTier; }
}
