package org.hytalehq.skillsplugin.player;

import org.hytalehq.skillsplugin.quest.QuestDef;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.storage.SkillPlayerData;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class SkillPlayer {

    private final UUID uuid;
    private String username;
    private final Map<SkillType, Skill> skills;
    private long achievementBits;

    public SkillPlayer(@NotNull SkillPlayerData data) {
        this.uuid = data.uuid();
        this.username = data.username();
        this.achievementBits = data.achievementBits();
        this.skills = new EnumMap<>(SkillType.class);

        skills.put(SkillType.FARMER, new Skill(SkillType.FARMER, data.farmerLevel(), data.farmerXP(), data.farmerTotalXP(), data.farmerPrestige(), data.farmerActions(), data.farmerQuestTier()));
        skills.put(SkillType.LUMBERJACK, new Skill(SkillType.LUMBERJACK, data.lumberjackLevel(), data.lumberjackXP(), data.lumberjackTotalXP(), data.lumberjackPrestige(), data.lumberjackActions(), data.lumberjackQuestTier()));
        skills.put(SkillType.HUNTER, new Skill(SkillType.HUNTER, data.hunterLevel(), data.hunterXP(), data.hunterTotalXP(), data.hunterPrestige(), data.hunterActions(), data.hunterQuestTier()));
        skills.put(SkillType.MINER, new Skill(SkillType.MINER, data.minerLevel(), data.minerXP(), data.minerTotalXP(), data.minerPrestige(), data.minerActions(), data.minerQuestTier()));
        skills.put(SkillType.ALCHEMIST, new Skill(SkillType.ALCHEMIST, data.alchemistLevel(), data.alchemistXP(), data.alchemistTotalXP(), data.alchemistPrestige(), data.alchemistActions(), data.alchemistQuestTier()));
        skills.put(SkillType.CRAFTER, new Skill(SkillType.CRAFTER, data.crafterLevel(), data.crafterXP(), data.crafterTotalXP(), data.crafterPrestige(), data.crafterActions(), data.crafterQuestTier()));
        skills.put(SkillType.BLACKSMITH, new Skill(SkillType.BLACKSMITH, data.blacksmithLevel(), data.blacksmithXP(), data.blacksmithTotalXP(), data.blacksmithPrestige(), data.blacksmithActions(), data.blacksmithQuestTier()));
        skills.put(SkillType.SLAYER, new Skill(SkillType.SLAYER, data.slayerLevel(), data.slayerXP(), data.slayerTotalXP(), data.slayerPrestige(), data.slayerActions(), data.slayerQuestTier()));

        for (Skill skill : skills.values()) {
            if (skill.getLevel() > Skill.MAX_LEVEL) {
                skill.setLevel(Skill.MAX_LEVEL);
                skill.setXP(0);
            }
            if (skill.getLevel() < 1) {
                skill.setLevel(1);
            }
            if (skill.getPrestige() < 0 || skill.getPrestige() > Skill.MAX_PRESTIGE) {
                skill.setPrestige(Math.max(0, Math.min(skill.getPrestige(), Skill.MAX_PRESTIGE)));
            }
            if (skill.getXP() < 0) {
                skill.setXP(0);
            }
            if (skill.getTotalXP() < 0) {
                skill.setTotalXP(0);
            }
            if (skill.getActionCount() < 0) {
                skill.setActionCount(0);
            }
            if (skill.getQuestTier() < 0 || skill.getQuestTier() > QuestDef.MAX_TIER) {
                skill.setQuestTier(Math.max(0, Math.min(skill.getQuestTier(), QuestDef.MAX_TIER)));
            }
        }
    }

    @NotNull
    public Skill getSkill(@NotNull SkillType type) {
        return skills.get(type);
    }

    @NotNull
    public Map<SkillType, Skill> getAllSkills() {
        return Collections.unmodifiableMap(skills);
    }

    @NotNull
    public SkillPlayerData toData() {
        Skill farmer = skills.get(SkillType.FARMER);
        Skill lumberjack = skills.get(SkillType.LUMBERJACK);
        Skill hunter = skills.get(SkillType.HUNTER);
        Skill miner = skills.get(SkillType.MINER);
        Skill alchemist = skills.get(SkillType.ALCHEMIST);
        Skill crafter = skills.get(SkillType.CRAFTER);
        Skill blacksmith = skills.get(SkillType.BLACKSMITH);
        Skill slayer = skills.get(SkillType.SLAYER);

        return new SkillPlayerData(
                uuid, username, System.currentTimeMillis(), achievementBits,
                farmer.getLevel(), farmer.getXP(), farmer.getTotalXP(), farmer.getPrestige(),
                farmer.getActionCount(), farmer.getQuestTier(),
                lumberjack.getLevel(), lumberjack.getXP(), lumberjack.getTotalXP(), lumberjack.getPrestige(),
                lumberjack.getActionCount(), lumberjack.getQuestTier(),
                hunter.getLevel(), hunter.getXP(), hunter.getTotalXP(), hunter.getPrestige(),
                hunter.getActionCount(), hunter.getQuestTier(),
                miner.getLevel(), miner.getXP(), miner.getTotalXP(), miner.getPrestige(),
                miner.getActionCount(), miner.getQuestTier(),
                alchemist.getLevel(), alchemist.getXP(), alchemist.getTotalXP(), alchemist.getPrestige(),
                alchemist.getActionCount(), alchemist.getQuestTier(),
                crafter.getLevel(), crafter.getXP(), crafter.getTotalXP(), crafter.getPrestige(),
                crafter.getActionCount(), crafter.getQuestTier(),
                blacksmith.getLevel(), blacksmith.getXP(), blacksmith.getTotalXP(), blacksmith.getPrestige(),
                blacksmith.getActionCount(), blacksmith.getQuestTier(),
                slayer.getLevel(), slayer.getXP(), slayer.getTotalXP(), slayer.getPrestige(),
                slayer.getActionCount(), slayer.getQuestTier()
        );
    }

    @NotNull public UUID getUuid() { return uuid; }
    @NotNull public String getUsername() { return username; }
    public void setUsername(@NotNull String username) { this.username = username; }
    public long getAchievementBits() { return achievementBits; }
    public void setAchievementBits(long achievementBits) { this.achievementBits = achievementBits; }
}
