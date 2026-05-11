package org.hytalehq.skillsplugin.skill.ability;

public record AbilityResult(boolean triggered, double value) {

    public static final AbilityResult NOT_TRIGGERED = new AbilityResult(false, 0.0);

    public static AbilityResult triggered(double value) {
        return new AbilityResult(true, value);
    }
}
