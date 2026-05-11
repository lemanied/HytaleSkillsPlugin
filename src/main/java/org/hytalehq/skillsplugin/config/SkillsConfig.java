package org.hytalehq.skillsplugin.config;

public class SkillsConfig {

    private int farmerXP = 5;
    private int lumberjackXP = 8;
    private int hunterXP = 15;
    private int minerXP = 10;
    private int slayerXP = 20;
    private int crafterXP = 5;
    private int blacksmithXP = 12;
    private int alchemistXP = 15;

    private double tierBasicMultiplier = 1.0;
    private double tierStrongMultiplier = 1.75;
    private double tierEliteMultiplier = 3.0;
    private double tierBossMultiplier = 5.0;

    private int maxLevel = 50;

    private int naturesGiftMinCoins = 10;
    private int naturesGiftMaxCoins = 25;

    public int getFarmerXP() { return farmerXP; }
    public int getLumberjackXP() { return lumberjackXP; }
    public int getHunterXP() { return hunterXP; }
    public int getMinerXP() { return minerXP; }
    public int getSlayerXP() { return slayerXP; }
    public int getCrafterXP() { return crafterXP; }
    public int getBlacksmithXP() { return blacksmithXP; }
    public int getAlchemistXP() { return alchemistXP; }
    public int getMaxLevel() { return maxLevel; }
    public double getTierBasicMultiplier() { return tierBasicMultiplier; }
    public double getTierStrongMultiplier() { return tierStrongMultiplier; }
    public double getTierEliteMultiplier() { return tierEliteMultiplier; }
    public double getTierBossMultiplier() { return tierBossMultiplier; }

    public double getMultiplierForTier(org.hytalehq.skillsplugin.system.MobTier tier) {
        return switch (tier) {
            case BASIC -> tierBasicMultiplier;
            case STRONG -> tierStrongMultiplier;
            case ELITE -> tierEliteMultiplier;
            case BOSS -> tierBossMultiplier;
        };
    }
    public int getNaturesGiftMinCoins() { return naturesGiftMinCoins; }
    public int getNaturesGiftMaxCoins() { return naturesGiftMaxCoins; }
}
