package org.hytalehq.skillsplugin.milestone;

import org.hytalehq.skillsplugin.quest.QuestDef;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.function.Predicate;

public enum AchievementDef {

    FIRST_STEPS(0, "First Steps", "Reach level 10 in any skill", "Leveling",
            skills -> anySkill(skills, s -> s.getLevel() >= 10)),

    GETTING_SERIOUS(1, "Getting Serious", "Reach level 25 in any skill", "Leveling",
            skills -> anySkill(skills, s -> s.getLevel() >= 25)),

    SKILL_MASTER(2, "Skill Master", "Reach level 50 in any skill", "Leveling",
            skills -> anySkill(skills, s -> s.getLevel() >= Skill.MAX_LEVEL)),

    WELL_ROUNDED(3, "Well-Rounded", "Reach level 10 in all skills", "Leveling",
            skills -> allSkills(skills, s -> s.getLevel() >= 10)),

    JACK_OF_ALL_TRADES(4, "Jack of All Trades", "Reach level 25 in all skills", "Leveling",
            skills -> allSkills(skills, s -> s.getLevel() >= 25)),

    MASTER_OF_ALL(5, "Master of All", "Reach level 50 in all skills", "Leveling",
            skills -> allSkills(skills, s -> s.getLevel() >= Skill.MAX_LEVEL)),

    PRESTIGE_INITIATE(6, "Prestige Initiate", "Prestige any skill", "Prestige",
            skills -> anySkill(skills, s -> s.getPrestige() >= 1)),

    PRESTIGE_VETERAN(7, "Prestige Veteran", "Prestige 4 different skills", "Prestige",
            skills -> countSkills(skills, s -> s.getPrestige() >= 1) >= 4),

    PRESTIGE_LEGEND(8, "Prestige Legend", "Prestige all 8 skills", "Prestige",
            skills -> allSkills(skills, s -> s.getPrestige() >= 1)),

    PRESTIGE_ELITE(9, "Prestige Elite", "Reach prestige 5 in any skill", "Prestige",
            skills -> anySkill(skills, s -> s.getPrestige() >= 5)),

    PRESTIGE_ASCENDED(10, "Prestige Ascended", "Reach prestige 10 in any skill", "Prestige",
            skills -> anySkill(skills, s -> s.getPrestige() >= Skill.MAX_PRESTIGE)),

    QUEST_BEGINNER(11, "Quest Beginner", "Complete a quest tier in any skill", "Quests",
            skills -> anySkill(skills, s -> s.getQuestTier() >= 1)),

    HALFWAY_THERE(12, "Halfway There", "Reach quest tier 4 in any skill", "Quests",
            skills -> anySkill(skills, s -> s.getQuestTier() >= 4)),

    QUEST_MASTER(13, "Quest Master", "Complete all quest tiers in any skill", "Quests",
            skills -> anySkill(skills, s -> s.getQuestTier() >= QuestDef.MAX_TIER)),

    QUEST_COMPLETIONIST(14, "Quest Completionist", "Complete all quest tiers in all skills", "Quests",
            skills -> allSkills(skills, s -> s.getQuestTier() >= QuestDef.MAX_TIER)),

    XP_GRINDER(15, "XP Grinder", "Earn 10,000 total XP across all skills", "XP",
            skills -> totalXP(skills) >= 10_000L),

    XP_HOARDER(16, "XP Hoarder", "Earn 100,000 total XP across all skills", "XP",
            skills -> totalXP(skills) >= 100_000L),

    XP_LEGEND(17, "XP Legend", "Earn 1,000,000 total XP across all skills", "XP",
            skills -> totalXP(skills) >= 1_000_000L),

    DEDICATED(18, "Dedicated", "Max any skill: level 50, prestige 10, all quests", "Ultimate",
            skills -> anySkill(skills, s ->
                    s.getLevel() >= Skill.MAX_LEVEL &&
                    s.getPrestige() >= Skill.MAX_PRESTIGE &&
                    s.getQuestTier() >= QuestDef.MAX_TIER)),

    TRUE_LEGEND(19, "True Legend", "Reach level 50 and prestige 10 in all skills", "Ultimate",
            skills -> allSkills(skills, s ->
                    s.getLevel() >= Skill.MAX_LEVEL &&
                    s.getPrestige() >= Skill.MAX_PRESTIGE)),

    PERFECTIONIST(20, "Perfectionist", "Max everything in all skills", "Ultimate",
            skills -> allSkills(skills, s ->
                    s.getLevel() >= Skill.MAX_LEVEL &&
                    s.getPrestige() >= Skill.MAX_PRESTIGE &&
                    s.getQuestTier() >= QuestDef.MAX_TIER));

    public static final int COUNT = 21;

    private final int bit;
    private final String displayName;
    private final String description;
    private final String category;
    private final Predicate<Map<SkillType, Skill>> condition;

    AchievementDef(int bit, @NotNull String displayName, @NotNull String description,
                   @NotNull String category, @NotNull Predicate<Map<SkillType, Skill>> condition) {
        this.bit = bit;
        this.displayName = displayName;
        this.description = description;
        this.category = category;
        this.condition = condition;
    }

    public int getBit() { return bit; }
    @NotNull public String getDisplayName() { return displayName; }
    @NotNull public String getDescription() { return description; }
    @NotNull public String getCategory() { return category; }

    public boolean isUnlocked(@NotNull Map<SkillType, Skill> skills) {
        return condition.test(skills);
    }

    private static boolean anySkill(@NotNull Map<SkillType, Skill> skills,
                                    @NotNull Predicate<Skill> test) {
        for (Skill s : skills.values()) {
            if (test.test(s)) return true;
        }
        return false;
    }

    private static boolean allSkills(@NotNull Map<SkillType, Skill> skills,
                                     @NotNull Predicate<Skill> test) {
        for (Skill s : skills.values()) {
            if (!test.test(s)) return false;
        }
        return true;
    }

    private static int countSkills(@NotNull Map<SkillType, Skill> skills,
                                   @NotNull Predicate<Skill> test) {
        int count = 0;
        for (Skill s : skills.values()) {
            if (test.test(s)) count++;
        }
        return count;
    }

    private static long totalXP(@NotNull Map<SkillType, Skill> skills) {
        long total = 0;
        for (Skill s : skills.values()) {
            total += s.getTotalXP();
        }
        return total;
    }
}
