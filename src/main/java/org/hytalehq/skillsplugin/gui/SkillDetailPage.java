package org.hytalehq.skillsplugin.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.skillsplugin.player.SkillPlayer;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.prestige.PrestigeService;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.skill.ability.AbilityDef;
import org.hytalehq.skillsplugin.skill.ability.AbilityRegistry;
import org.hytalehq.skillsplugin.xp.SkillLevelService;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

public class SkillDetailPage {

    public static void open(@NotNull PlayerRef playerRef,
                            @NotNull Store<EntityStore> store,
                            @NotNull SkillPlayerManager playerManager,
                            @NotNull SkillLevelService levelService,
                            @NotNull PrestigeService prestigeService,
                            @NotNull SkillType skillType) {

        UUID uuid = playerRef.getUuid();
        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);

        int level = 1;
        int xp = 0;
        long totalXP = 0;
        int xpNeeded = levelService.getXPForNextLevel(1);
        int progressPercent = 0;
        int prestige = 0;

        if (player != null) {
            Skill skill = player.getSkill(skillType);
            level = skill.getLevel();
            xp = skill.getXP();
            totalXP = skill.getTotalXP();
            xpNeeded = levelService.getXPForNextLevel(level);
            progressPercent = xpNeeded > 0 ? (int) ((double) xp / xpNeeded * 100) : 100;
            if (progressPercent > 100) progressPercent = 100;
            prestige = skill.getPrestige();
        }

        String prestigeSection;
        if (prestige > 0) {
            String stars = "P" + prestige;
            prestigeSection = String.format("""
                <div style="layout-mode: Left; padding-top: 4;">
                    <p style="color: #FFD700; font-size: 12; font-weight: bold;">Prestige: %s (%d/%d)</p>
                </div>
                <div style="layout-mode: Left; padding-top: 2;">
                    <p style="color: #55FF55; font-size: 11;">+%d%% XP</p>
                    <p style="color: #55FFFF; font-size: 11; padding-left: 8;">+%d%% Ability Power</p>
                </div>
                """, stars, prestige, Skill.MAX_PRESTIGE, prestige * 10, prestige * 5);
        } else {
            prestigeSection = "";
        }

        List<AbilityDef> abilities = AbilityRegistry.getAbilitiesForSkill(skillType);
        StringBuilder abilityRows = new StringBuilder();
        for (AbilityDef ability : abilities) {
            boolean unlocked = level >= ability.getUnlockLevel();
            double value = ability.getValueAtLevel(level);

            int nextMilestone = ability.getNextMilestone(level);
            String nextText = nextMilestone > 0
                    ? String.format("Next at Level %d", nextMilestone)
                    : "Max reached";

            if (unlocked) {
                abilityRows.append(String.format("""
                    <div style="layout-mode: Top; padding: 6; anchor-height: 70;">
                        <p style="color: #FF55FF; font-weight: bold; font-size: 14;">%s</p>
                        <p style="color: #FFFFFF; font-size: 12;">%s</p>
                        <div style="layout-mode: Left;">
                            <p style="color: #55FFFF; font-size: 11;">Value: %.1f</p>
                            <p style="color: #AAAAAA; font-size: 11; padding-left: 12;">%s</p>
                        </div>
                    </div>
                    """, ability.getDisplayName(), ability.getDescription(), value, nextText));
            } else {
                abilityRows.append(String.format("""
                    <div style="layout-mode: Top; padding: 6; anchor-height: 50;">
                        <p style="color: #555555; font-weight: bold; font-size: 14;">%s (Locked)</p>
                        <p style="color: #555555; font-size: 12;">Unlocks at Level %d</p>
                    </div>
                    """, ability.getDisplayName(), ability.getUnlockLevel()));
            }
        }

        String skillColor = skillType.getColor();
        String html = String.format("""
            <style>
                .detail-container { anchor-width: 420; anchor-height: 430; }
            </style>
            <div class="page-overlay">
                <div class="decorated-container detail-container" data-hyui-title="%s">
                    <div class="container-contents" style="layout-mode: TopScrolling;">
                        <div style="layout-mode: Top; padding: 10;">
                            <p style="color: #AAAAAA; font-size: 13;">%s</p>
                            <div style="anchor-height: 8;"></div>
                            <div style="layout-mode: Left;">
                                <p style="color: %s; font-weight: bold; font-size: 18;">Level %d</p>
                                <p style="color: #AAAAAA; font-size: 14; padding-left: 8;">/ %d</p>
                            </div>
                            <div style="anchor-height: 4;"></div>
                            <div style="layout-mode: Left;">
                                <p style="color: #55FFFF; font-size: 13;">XP: %d / %d</p>
                                <p style="color: #55FF55; font-size: 13; padding-left: 12;">(%d%%)</p>
                            </div>
                            <div style="anchor-height: 4;"></div>
                            <p style="color: #FFA500; font-size: 12;">Total XP: %d</p>
                            %s
                            <div style="anchor-height: 12;"></div>
                            <p style="color: %s; font-weight: bold; font-size: 15;">Abilities</p>
                            <div style="anchor-height: 4;"></div>
                            %s
                            <div style="anchor-height: 12;"></div>
                            <button id="btn-back" style="anchor-height: 36;">Back</button>
                        </div>
                    </div>
                </div>
            </div>
            """,
                skillType.getDisplayName(),
                skillType.getDescription(),
                skillColor, level, Skill.MAX_LEVEL,
                xp, xpNeeded, progressPercent,
                totalXP,
                prestigeSection,
                skillColor,
                abilityRows.toString()
        );

        PageBuilder page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html)
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    SkillsMainPage.open(playerRef, store, playerManager, levelService, prestigeService, skillType);
                });

        page.open(store);
    }
}
