package org.hytalehq.skillsplugin.xp;

public class SkillLevelService {

    public int getXPForNextLevel(int currentLevel) {
        return 100 + (currentLevel * 75);
    }

    public int getTotalXPForLevel(int targetLevel) {
        int total = 0;
        for (int i = 1; i < targetLevel; i++) {
            total += getXPForNextLevel(i);
        }
        return total;
    }

    public LevelProgress calculateProgress(int currentXP, int currentLevel) {
        int xpForNext = getXPForNextLevel(currentLevel);
        double percentage = xpForNext > 0 ? (double) currentXP / xpForNext * 100.0 : 100.0;
        return new LevelProgress(currentLevel, currentXP, xpForNext, percentage);
    }

    public record LevelProgress(int level, int currentXP, int xpForNext, double percentage) {}
}
