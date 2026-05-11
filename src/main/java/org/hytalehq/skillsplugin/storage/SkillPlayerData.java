package org.hytalehq.skillsplugin.storage;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public record SkillPlayerData(
        @NotNull UUID uuid,
        @NotNull String username,
        long lastSeen,
        long achievementBits,

        int farmerLevel, int farmerXP, long farmerTotalXP, int farmerPrestige,
        int farmerActions, int farmerQuestTier,

        int lumberjackLevel, int lumberjackXP, long lumberjackTotalXP, int lumberjackPrestige,
        int lumberjackActions, int lumberjackQuestTier,

        int hunterLevel, int hunterXP, long hunterTotalXP, int hunterPrestige,
        int hunterActions, int hunterQuestTier,

        int minerLevel, int minerXP, long minerTotalXP, int minerPrestige,
        int minerActions, int minerQuestTier,

        int alchemistLevel, int alchemistXP, long alchemistTotalXP, int alchemistPrestige,
        int alchemistActions, int alchemistQuestTier,

        int crafterLevel, int crafterXP, long crafterTotalXP, int crafterPrestige,
        int crafterActions, int crafterQuestTier,

        int blacksmithLevel, int blacksmithXP, long blacksmithTotalXP, int blacksmithPrestige,
        int blacksmithActions, int blacksmithQuestTier,

        int slayerLevel, int slayerXP, long slayerTotalXP, int slayerPrestige,
        int slayerActions, int slayerQuestTier
) {

    @NotNull
    public static SkillPlayerData createNew(@NotNull UUID uuid, @NotNull String username) {
        return new SkillPlayerData(
                uuid, username, System.currentTimeMillis(),
                0L,
                1, 0, 0L, 0, 0, 0,
                1, 0, 0L, 0, 0, 0,
                1, 0, 0L, 0, 0, 0,
                1, 0, 0L, 0, 0, 0,
                1, 0, 0L, 0, 0, 0,
                1, 0, 0L, 0, 0, 0,
                1, 0, 0L, 0, 0, 0,
                1, 0, 0L, 0, 0, 0
        );
    }
}
