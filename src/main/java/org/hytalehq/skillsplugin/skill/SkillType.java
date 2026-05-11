package org.hytalehq.skillsplugin.skill;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public enum SkillType {

    FARMER("Farmer", "Farming Crops", "#55FF55"),
    LUMBERJACK("Lumberjack", "Cutting Wood", "#DEB887"),
    HUNTER("Hunter", "Killing Passive Mobs", "#FF5555"),
    MINER("Miner", "Mining Ores", "#55FFFF"),
    ALCHEMIST("Alchemist", "Brewing Potions", "#FF55FF"),
    CRAFTER("Crafter", "Crafting Items", "#FFFF55"),
    BLACKSMITH("Blacksmith", "Crafting Armor & Weapons", "#FFA500"),
    SLAYER("Slayer", "Killing Hostile Mobs", "#AA55FF");

    private final String displayName;
    private final String description;
    private final String color;

    SkillType(@NotNull String displayName, @NotNull String description, @NotNull String color) {
        this.displayName = displayName;
        this.description = description;
        this.color = color;
    }

    @NotNull
    public String getDisplayName() {
        return displayName;
    }

    @NotNull
    public String getDescription() {
        return description;
    }

    @NotNull
    public String getColor() {
        return color;
    }

    @Nullable
    public static SkillType fromName(@NotNull String name) {
        for (SkillType type : values()) {
            if (type.name().equalsIgnoreCase(name) || type.displayName.equalsIgnoreCase(name)) {
                return type;
            }
        }
        return null;
    }
}
