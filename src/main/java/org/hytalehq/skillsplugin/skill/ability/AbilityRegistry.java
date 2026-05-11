package org.hytalehq.skillsplugin.skill.ability;

import com.hypixel.hytale.logger.HytaleLogger;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class AbilityRegistry {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final Map<String, AbilityDef> ABILITIES = new LinkedHashMap<>();
    private static final Map<SkillType, List<AbilityDef>> ABILITIES_BY_SKILL = new EnumMap<>(SkillType.class);

    private static final ConcurrentHashMap<String, Integer> MISS_STREAKS = new ConcurrentHashMap<>();
    private static final double PITY_BONUS_PER_MISS = 0.5;
    private static final int MAX_MISS_STREAK = 40;

    static {

        register(new AbilityDef("farmers_fortune", "Farmer's Fortune",
                "Chance to receive extra crops when harvesting",
                SkillType.FARMER, 5,
                Map.of(5, 0.0, 10, 1.5, 20, 2.0, 30, 4.0, 40, 5.0)));

        register(new AbilityDef("golden_harvest", "Golden Harvest",
                "Doubles crops harvested for a short period",
                SkillType.FARMER, 25,
                Map.of(25, 0.0, 30, 5.0, 35, 6.0, 40, 7.0, 45, 8.0, 50, 10.0)));

        register(new AbilityDef("chain_chop", "Chain Chop",
                "Chance to break nearby logs instantly",
                SkillType.LUMBERJACK, 5,
                Map.of(5, 0.0, 10, 2.5, 20, 3.5, 30, 4.5, 40, 5.0)));

        register(new AbilityDef("natures_gift", "Nature's Gift",
                "Chance to receive coins when cutting trees",
                SkillType.LUMBERJACK, 25,
                Map.of(25, 0.0, 30, 0.5, 35, 1.0, 40, 1.5, 45, 2.0, 50, 2.5)));

        register(new AbilityDef("hunters_gathering", "Hunter's Gathering",
                "Chance to receive bonus XP from passive mobs",
                SkillType.HUNTER, 5,
                Map.of(5, 0.0, 10, 1.0, 20, 2.0, 30, 3.0, 40, 4.0, 50, 5.0)));

        register(new AbilityDef("hunters_strength", "Hunter's Strength",
                "Temporary damage boost after killing passive mobs",
                SkillType.HUNTER, 25,
                Map.of(25, 0.0, 30, 1.0, 35, 2.0, 40, 3.0, 50, 5.0)));

        register(new AbilityDef("auto_smelter", "Auto Smelter",
                "Chance to automatically smelt ores",
                SkillType.MINER, 5,
                Map.of(5, 0.0, 10, 1.5, 20, 2.5, 30, 4.0, 40, 5.0)));

        register(new AbilityDef("miners_luck", "Miner's Luck",
                "Chance to receive extra ores",
                SkillType.MINER, 25,
                Map.of(25, 0.0, 30, 3.0, 35, 4.0, 40, 5.0, 45, 7.0, 50, 10.0)));

        register(new AbilityDef("execution", "Execution",
                "Chance to deal massive bonus damage to hostile mobs",
                SkillType.SLAYER, 5,
                Map.of(5, 0.0, 10, 2.0, 20, 4.0, 30, 6.0, 40, 8.0, 50, 10.0)));

        register(new AbilityDef("bloodlust", "Bloodlust",
                "Temporary strength boost after killing hostile mobs",
                SkillType.SLAYER, 25,
                Map.of(25, 0.0, 30, 2.0, 35, 4.0, 40, 6.0, 45, 8.0, 50, 10.0)));

        register(new AbilityDef("reinforced_crafting", "Reinforced Crafting",
                "Chance to craft armor and weapons with bonus durability",
                SkillType.BLACKSMITH, 5,
                Map.of(5, 0.0, 10, 1.0, 20, 2.0, 30, 3.0, 40, 4.0, 50, 5.0)));

        register(new AbilityDef("master_forging", "Master Forging",
                "Chance to craft armor and weapons with improved stats",
                SkillType.BLACKSMITH, 25,
                Map.of(25, 0.0, 30, 1.0, 35, 2.0, 40, 3.0, 50, 5.0)));

        register(new AbilityDef("double_distill", "Double Distill",
                "Chance to brew double potions",
                SkillType.ALCHEMIST, 5,
                Map.of(5, 0.0, 10, 1.0, 20, 2.0, 30, 3.0, 40, 4.0, 50, 5.0)));

        register(new AbilityDef("potent_brew", "Potent Brew",
                "Chance to increase potion duration",
                SkillType.ALCHEMIST, 25,
                Map.of(25, 0.0, 30, 1.0, 35, 2.0, 40, 3.0, 50, 5.0)));

        register(new AbilityDef("resourceful", "Resourceful",
                "Chance to not consume crafting materials",
                SkillType.CRAFTER, 5,
                Map.of(5, 0.0, 10, 0.5, 20, 1.0, 30, 1.5, 40, 2.0, 50, 3.0)));

        register(new AbilityDef("efficient_production", "Efficient Production",
                "Chance to craft double output",
                SkillType.CRAFTER, 25,
                Map.of(25, 0.0, 30, 1.0, 35, 2.0, 40, 3.0, 50, 5.0)));
    }

    private static void register(@NotNull AbilityDef ability) {
        ABILITIES.put(ability.getId(), ability);
        ABILITIES_BY_SKILL.computeIfAbsent(ability.getSkillType(), k -> new ArrayList<>()).add(ability);
    }

    @Nullable
    public static AbilityDef getAbility(@NotNull String id) {
        return ABILITIES.get(id);
    }

    @NotNull
    public static List<AbilityDef> getAbilitiesForSkill(@NotNull SkillType skillType) {
        return ABILITIES_BY_SKILL.getOrDefault(skillType, Collections.emptyList());
    }

    @NotNull
    public static Collection<AbilityDef> getAllAbilities() {
        return Collections.unmodifiableCollection(ABILITIES.values());
    }

    @NotNull
    public static AbilityResult rollChance(@NotNull AbilityDef ability, int level) {
        return rollChance(ability, level, null);
    }

    @NotNull
    public static AbilityResult rollChance(@NotNull AbilityDef ability, int level, @Nullable String pityKey) {
        double baseChance = ability.getValueAtLevel(level);
        if (baseChance <= 0.0) {
            LOGGER.atFine().log("Ability " + ability.getId() + " chance=0 at level " + level + " (unlock=" + ability.getUnlockLevel() + ")");
            return AbilityResult.NOT_TRIGGERED;
        }

        int missStreak = (pityKey != null) ? MISS_STREAKS.getOrDefault(pityKey, 0) : 0;
        int cappedStreak = Math.min(missStreak, MAX_MISS_STREAK);
        double effectiveChance = Math.min(baseChance + cappedStreak * PITY_BONUS_PER_MISS, 100.0);

        double roll = ThreadLocalRandom.current().nextDouble(100.0);
        boolean triggered = roll < effectiveChance;

        if (pityKey != null) {
            if (triggered) {
                MISS_STREAKS.remove(pityKey);
            } else {
                MISS_STREAKS.put(pityKey, missStreak + 1);
            }
        }

        LOGGER.atInfo().log("Ability " + ability.getId() + " level=" + level +
                " chance=" + String.format("%.1f", baseChance) + "%" +
                (cappedStreak > 0 ? " (+" + String.format("%.1f", cappedStreak * PITY_BONUS_PER_MISS) + "% pity, effective=" + String.format("%.1f", effectiveChance) + "%)" : "") +
                " roll=" + String.format("%.2f", roll) + " -> " + (triggered ? "TRIGGERED" : "missed"));

        return triggered ? AbilityResult.triggered(effectiveChance) : AbilityResult.NOT_TRIGGERED;
    }

    @NotNull
    public static AbilityResult rollChanceWithMultiplier(@NotNull AbilityDef ability, int level,
                                                         @Nullable String pityKey, double multiplier) {
        double baseChance = ability.getValueAtLevel(level) * multiplier;
        if (baseChance <= 0.0) {
            return AbilityResult.NOT_TRIGGERED;
        }

        int missStreak = (pityKey != null) ? MISS_STREAKS.getOrDefault(pityKey, 0) : 0;
        int cappedStreak = Math.min(missStreak, MAX_MISS_STREAK);
        double effectiveChance = Math.min(baseChance + cappedStreak * PITY_BONUS_PER_MISS, 100.0);

        double roll = ThreadLocalRandom.current().nextDouble(100.0);
        boolean triggered = roll < effectiveChance;

        if (pityKey != null) {
            if (triggered) {
                MISS_STREAKS.remove(pityKey);
            } else {
                MISS_STREAKS.put(pityKey, missStreak + 1);
            }
        }

        LOGGER.atInfo().log("Ability " + ability.getId() + " level=" + level +
                " chance=" + String.format("%.1f", baseChance) + "%" +
                (multiplier > 1.0 ? " (prestige x" + String.format("%.2f", multiplier) + ")" : "") +
                (cappedStreak > 0 ? " (+" + String.format("%.1f", cappedStreak * PITY_BONUS_PER_MISS) + "% pity, effective=" + String.format("%.1f", effectiveChance) + "%)" : "") +
                " roll=" + String.format("%.2f", roll) + " -> " + (triggered ? "TRIGGERED" : "missed"));

        return triggered ? AbilityResult.triggered(effectiveChance) : AbilityResult.NOT_TRIGGERED;
    }

    public static void clearPity(@NotNull String playerUuid) {
        MISS_STREAKS.keySet().removeIf(key -> key.startsWith(playerUuid + ":"));
    }

    private AbilityRegistry() {}
}
