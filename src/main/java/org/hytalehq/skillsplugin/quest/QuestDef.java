package org.hytalehq.skillsplugin.quest;

import org.hytalehq.skillsplugin.skill.SkillType;
import org.jetbrains.annotations.NotNull;

public final class QuestDef {

    public static final int MAX_TIER = 8;

    public static final int[] REQUIRED_ACTIONS = {20, 50, 100, 250, 500, 1000, 2500, 5000};

    public static final int[] XP_REWARDS = {50, 150, 300, 750, 1500, 3000, 7500, 15000};

    public static final int[] ITEM_QUANTITIES = {1, 1, 2, 2, 3, 3, 4, 5};

    private QuestDef() {}

    @NotNull
    public static String getDescription(@NotNull SkillType type, int tier) {
        int required = REQUIRED_ACTIONS[tier];
        return switch (type) {
            case FARMER -> "Harvest " + required + " crops";
            case LUMBERJACK -> "Chop " + required + " logs";
            case MINER -> "Mine " + required + " ores";
            case HUNTER -> "Hunt " + required + " passive mobs";
            case SLAYER -> "Slay " + required + " hostile mobs";
            case CRAFTER -> "Craft " + required + " items";
            case BLACKSMITH -> "Forge " + required + " armor & weapons";
            case ALCHEMIST -> "Brew " + required + " potions";
        };
    }

    @NotNull
    public static String getItemReward(@NotNull SkillType type) {
        return switch (type) {
            case FARMER -> "Food_Pie_Apple";
            case LUMBERJACK -> "Wood_Lightwood_Planks";
            case MINER -> "Ingredient_Bar_Iron";
            case HUNTER -> "Ingredient_Leather_Light";
            case SLAYER -> "Ingredient_Bone_Fragment";
            case CRAFTER -> "Wood_Lightwood_Planks";
            case BLACKSMITH -> "Ingredient_Bar_Iron";
            case ALCHEMIST -> "Potion_Health_Lesser";
        };
    }

    public static int getItemQuantity(int tier) {
        return ITEM_QUANTITIES[tier];
    }

    public static int getRequiredActions(int tier) {
        return REQUIRED_ACTIONS[tier];
    }

    public static int getXPReward(int tier) {
        return XP_REWARDS[tier];
    }
}
