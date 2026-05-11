package org.hytalehq.skillsplugin.skill.ability;

import org.hytalehq.skillsplugin.skill.SkillType;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public class AbilityDef {

    private final String id;
    private final String displayName;
    private final String description;
    private final SkillType skillType;
    private final int unlockLevel;
    private final NavigableMap<Integer, Double> progression;

    public AbilityDef(@NotNull String id,
                      @NotNull String displayName,
                      @NotNull String description,
                      @NotNull SkillType skillType,
                      int unlockLevel,
                      @NotNull Map<Integer, Double> progression) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.skillType = skillType;
        this.unlockLevel = unlockLevel;
        this.progression = new TreeMap<>(progression);
    }

    public double getValueAtLevel(int level) {
        if (level < unlockLevel) {
            return 0.0;
        }
        Map.Entry<Integer, Double> entry = progression.floorEntry(level);
        return entry != null ? entry.getValue() : 0.0;
    }

    public boolean isUnlocked(int level) {
        return level >= unlockLevel;
    }

    public int getNextMilestone(int level) {
        Map.Entry<Integer, Double> entry = progression.higherEntry(level);
        return entry != null ? entry.getKey() : -1;
    }

    @NotNull public String getId() { return id; }
    @NotNull public String getDisplayName() { return displayName; }
    @NotNull public String getDescription() { return description; }
    @NotNull public SkillType getSkillType() { return skillType; }
    public int getUnlockLevel() { return unlockLevel; }
    @NotNull public NavigableMap<Integer, Double> getProgression() { return progression; }
}
