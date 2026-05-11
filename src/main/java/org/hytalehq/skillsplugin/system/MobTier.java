package org.hytalehq.skillsplugin.system;

public enum MobTier {

    BASIC(1.0),

    STRONG(1.75),

    ELITE(3.0),

    BOSS(5.0);

    private final double defaultMultiplier;

    MobTier(double defaultMultiplier) {
        this.defaultMultiplier = defaultMultiplier;
    }

    public double getDefaultMultiplier() {
        return defaultMultiplier;
    }
}
