package org.hytalehq.skillsplugin.integration;

import com.hypixel.hytale.logger.HytaleLogger;

import java.lang.reflect.Method;

public class EconomyBridge {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static EconomyBridge instance;

    private boolean available = false;
    private Method getAchievementServiceInstance;
    private Method checkStatAchievementsMethod;

    private EconomyBridge() {
    }

    public static void initialize() {
        EconomyBridge bridge = new EconomyBridge();

        try {
            Class<?> achievementServiceClass = Class.forName(
                "org.hytalehq.economy.service.AchievementService");
            bridge.getAchievementServiceInstance = achievementServiceClass.getMethod("getInstance");
            bridge.checkStatAchievementsMethod = achievementServiceClass.getMethod(
                "checkStatAchievements", String.class);

            Object serviceInstance = bridge.getAchievementServiceInstance.invoke(null);
            if (serviceInstance != null) {
                bridge.available = true;
                LOGGER.atInfo().log("EconomyBridge connected to Economy AchievementService.");
            } else {
                LOGGER.atInfo().log("Economy plugin found but AchievementService not initialized yet.");
            }

        } catch (ClassNotFoundException e) {
            LOGGER.atInfo().log("Economy plugin not found — skill events won't trigger economy achievements.");
        } catch (Exception e) {
            LOGGER.atWarning().log("Failed to connect to Economy plugin: " + e.getMessage());
        }

        instance = bridge;
    }

    public static EconomyBridge getInstance() {
        return instance;
    }

    public boolean isAvailable() {
        return available;
    }

    public void notifySkillProgress(String username) {
        if (!available) return;

        try {
            Object service = getAchievementServiceInstance.invoke(null);
            if (service != null) {
                checkStatAchievementsMethod.invoke(service, username);
            }
        } catch (Exception e) {
            LOGGER.atWarning().log("Failed to notify Economy of skill progress for " + username + ": " + e.getMessage());
        }
    }
}
