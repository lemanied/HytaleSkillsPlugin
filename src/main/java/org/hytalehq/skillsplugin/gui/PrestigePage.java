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
import org.hytalehq.skillsplugin.xp.SkillLevelService;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class PrestigePage {

    public static void open(@NotNull PlayerRef playerRef,
                            @NotNull Store<EntityStore> store,
                            @NotNull SkillPlayerManager playerManager,
                            @NotNull SkillLevelService levelService,
                            @NotNull PrestigeService prestigeService) {

        UUID uuid = playerRef.getUuid();
        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);

        StringBuilder rows = new StringBuilder();
        for (SkillType type : SkillType.values()) {
            Skill skill = player != null ? player.getSkill(type) : new Skill(type);
            int level = skill.getLevel();
            int prestige = skill.getPrestige();
            boolean canPrestige = level >= Skill.MAX_LEVEL && prestige < Skill.MAX_PRESTIGE;
            boolean maxPrestige = prestige >= Skill.MAX_PRESTIGE;
            boolean isEvenRow = (type.ordinal() % 2 == 0);

            String starsText = prestige > 0 ? "P" + prestige : "None";
            String starsColor = prestige > 0 ? "#FFD700" : "#555555";
            String bgDefault = isEvenRow ? "rgba(18, 18, 28, 0.7)" : "rgba(25, 25, 36, 0.7)";

            String statusText;
            String statusColor;
            if (maxPrestige) {
                statusText = "MAX PRESTIGE";
                statusColor = "#FFD700";
            } else if (canPrestige) {
                statusText = "READY!";
                statusColor = "#55FF55";
            } else {
                statusText = "Level " + level + " / " + Skill.MAX_LEVEL;
                statusColor = "#888888";
            }

            String buttonId = "prestige-" + type.name().toLowerCase();

            if (canPrestige) {
                rows.append(String.format("""
                    <div style="layout-mode: Left; anchor-height: 64; padding: 0; overflow: hidden; background-color: %s;">
                        <div style="anchor-width: 4; anchor-height: 64; background-color: %s;"></div>
                        <div style="layout-mode: Top; flex-weight: 1; padding-left: 10; padding-top: 8;">
                            <p style="color: %s; font-weight: bold; font-size: 14;">%s</p>
                            <div style="layout-mode: Left; padding-top: 3;">
                                <p style="color: %s; font-size: 11;">%s</p>
                                <p style="color: %s; font-size: 11; padding-left: 8;">%s</p>
                            </div>
                        </div>
                        <div style="padding: 8; padding-right: 10;">
                            <button id="%s" class="custom-button"
                                    data-hyui-default-bg="rgba(180,140,20,0.3)"
                                    data-hyui-hovered-bg="rgba(200,160,30,0.5)"
                                    data-hyui-pressed-bg="rgba(220,180,40,0.7)"
                                    style="anchor-width: 115; anchor-height: 30;">
                                <p style="color: #FFD700; font-weight: bold; font-size: 11;">PRESTIGE</p>
                            </button>
                        </div>
                    </div>
                    <div style="anchor-height: 4;"></div>
                    """,
                        bgDefault,
                        type.getColor(),
                        type.getColor(), type.getDisplayName(),
                        starsColor, starsText,
                        statusColor, statusText,
                        buttonId
                ));
            } else {
                rows.append(String.format("""
                    <div style="layout-mode: Left; anchor-height: 64; padding: 0; overflow: hidden; background-color: %s;">
                        <div style="anchor-width: 4; anchor-height: 64; background-color: %s;"></div>
                        <div style="layout-mode: Top; flex-weight: 1; padding-left: 10; padding-top: 8;">
                            <p style="color: %s; font-weight: bold; font-size: 14;">%s</p>
                            <div style="layout-mode: Left; padding-top: 3;">
                                <p style="color: %s; font-size: 11;">%s</p>
                                <p style="color: %s; font-size: 11; padding-left: 8;">%s</p>
                            </div>
                        </div>
                        <div style="padding: 8; padding-right: 10; anchor-width: 115;">
                            <p style="color: %s; font-size: 11; font-weight: bold;">%s</p>
                        </div>
                    </div>
                    <div style="anchor-height: 4;"></div>
                    """,
                        bgDefault,
                        type.getColor(),
                        type.getColor(), type.getDisplayName(),
                        starsColor, starsText,
                        statusColor, statusText,
                        maxPrestige ? "#FFD700" : "#555555",
                        maxPrestige ? "MAXED" : "LOCKED"
                ));
            }
        }

        rows.append("""
            <div style="anchor-height: 12;"></div>
            <p style="color: #FFD700; font-weight: bold; font-size: 13;">Prestige Benefits (per level):</p>
            <div style="anchor-height: 4;"></div>
            <p style="color: #55FF55; font-size: 11;">+10% XP gain for that skill</p>
            <p style="color: #55FFFF; font-size: 11;">+5% ability power for that skill</p>
            <p style="color: #FFD700; font-size: 11;">Prestige badge next to skill name</p>
            """);

        String html = String.format("""
            <style>
                .skills-container { anchor-width: 560; anchor-height: 750; }
                @TabActiveBg         { background-color: rgba(50, 50, 80, 0.9); }
                @TabActiveHoveredBg  { background-color: rgba(60, 60, 90, 0.95); }
                @TabActivePressedBg  { background-color: rgba(70, 70, 100, 1.0); }
                @TabInactiveBg       { background-color: rgba(20, 20, 35, 0.6); }
                @TabInactiveHoveredBg { background-color: rgba(35, 35, 55, 0.7); }
                @TabInactivePressedBg { background-color: rgba(45, 45, 65, 0.8); }
            </style>
            <div class="page-overlay">
                <div class="decorated-container skills-container" data-hyui-title="Skills">
                    <div class="container-contents" style="layout-mode: Top;">
                        <div style="layout-mode: Left; anchor-height: 36; padding: 6; padding-bottom: 0;">
                            <button id="tab-skills" class="custom-button"
                                    data-hyui-default-bg="@TabInactiveBg"
                                    data-hyui-hovered-bg="@TabInactiveHoveredBg"
                                    data-hyui-pressed-bg="@TabInactivePressedBg"
                                    style="flex-weight: 1; anchor-height: 30;">
                                <p style="color: #AAAAAA; font-size: 13;">Skills</p>
                            </button>
                            <div style="anchor-width: 4;"></div>
                            <button id="tab-prestige" class="custom-button"
                                    data-hyui-default-bg="@TabActiveBg"
                                    data-hyui-hovered-bg="@TabActiveHoveredBg"
                                    data-hyui-pressed-bg="@TabActivePressedBg"
                                    style="flex-weight: 1; anchor-height: 30;">
                                <p style="color: #FFFFFF; font-weight: bold; font-size: 13;">Prestige</p>
                            </button>
                            <div style="anchor-width: 4;"></div>
                            <button id="tab-quests" class="custom-button"
                                    data-hyui-default-bg="@TabInactiveBg"
                                    data-hyui-hovered-bg="@TabInactiveHoveredBg"
                                    data-hyui-pressed-bg="@TabInactivePressedBg"
                                    style="flex-weight: 1; anchor-height: 30;">
                                <p style="color: #AAAAAA; font-size: 13;">Quests</p>
                            </button>
                            <div style="anchor-width: 4;"></div>
                            <button id="tab-milestones" class="custom-button"
                                    data-hyui-default-bg="@TabInactiveBg"
                                    data-hyui-hovered-bg="@TabInactiveHoveredBg"
                                    data-hyui-pressed-bg="@TabInactivePressedBg"
                                    style="flex-weight: 1; anchor-height: 30;">
                                <p style="color: #AAAAAA; font-size: 13;">Milestones</p>
                            </button>
                        </div>
                        <div style="layout-mode: TopScrolling; flex-weight: 1;">
                            <div style="layout-mode: Top; padding: 10;">
                                %s
                            </div>
                        </div>
                    </div>
                </div>
            </div>
            """, rows.toString());

        PageBuilder page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html);

        page = page.addEventListener("tab-skills",
                CustomUIEventBindingType.Activating, (data, ctx) -> {
                    SkillsMainPage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        page = page.addEventListener("tab-quests",
                CustomUIEventBindingType.Activating, (data, ctx) -> {
                    QuestsPage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        page = page.addEventListener("tab-milestones",
                CustomUIEventBindingType.Activating, (data, ctx) -> {
                    MilestonesPage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        for (SkillType type : SkillType.values()) {
            if (player != null) {
                Skill skill = player.getSkill(type);
                if (skill.getLevel() >= Skill.MAX_LEVEL && skill.getPrestige() < Skill.MAX_PRESTIGE) {
                    final SkillType st = type;
                    String buttonId = "prestige-" + type.name().toLowerCase();
                    page = page.addEventListener(buttonId,
                            CustomUIEventBindingType.Activating, (data, ctx) -> {
                                PrestigeConfirmPage.open(playerRef, store, playerManager, levelService, prestigeService, st);
                            });
                }
            }
        }

        page.open(store);
    }
}
