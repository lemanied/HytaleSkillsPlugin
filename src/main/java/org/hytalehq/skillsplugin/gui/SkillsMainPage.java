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
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class SkillsMainPage {

    public static void open(@NotNull PlayerRef playerRef,
                            @NotNull Store<EntityStore> store,
                            @NotNull SkillPlayerManager playerManager,
                            @NotNull SkillLevelService levelService,
                            @NotNull PrestigeService prestigeService) {
        open(playerRef, store, playerManager, levelService, prestigeService, null);
    }

    public static void open(@NotNull PlayerRef playerRef,
                            @NotNull Store<EntityStore> store,
                            @NotNull SkillPlayerManager playerManager,
                            @NotNull SkillLevelService levelService,
                            @NotNull PrestigeService prestigeService,
                            @Nullable SkillType selectedSkill) {

        UUID uuid = playerRef.getUuid();
        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);

        StringBuilder rows = new StringBuilder();
        for (SkillType type : SkillType.values()) {
            int level = 1;
            int xp = 0;
            int xpNeeded = levelService.getXPForNextLevel(1);
            int prestige = 0;

            if (player != null) {
                Skill skill = player.getSkill(type);
                level = skill.getLevel();
                xp = skill.getXP();
                xpNeeded = levelService.getXPForNextLevel(level);
                prestige = skill.getPrestige();
            }

            String prestigeStars = prestige > 0 ? " [P" + prestige + "]" : "";

            String skillId = type.name().toLowerCase();
            boolean isMaxLevel = level >= Skill.MAX_LEVEL;
            boolean isSelected = (type == selectedSkill);
            boolean isEvenRow = (type.ordinal() % 2 == 0);

            String bgDefault;
            if (isSelected) {
                bgDefault = "@RowSelDefaultBg";
            } else {
                bgDefault = isEvenRow ? "@RowEvenBg" : "@RowOddBg";
            }
            String bgHovered = isSelected ? "@RowSelHoveredBg" : "@RowHoveredBg";
            String bgPressed = isSelected ? "@RowSelPressedBg" : "@RowPressedBg";
            int accentWidth  = isSelected ? 6 : 4;
            String detailsBg    = isSelected ? "rgba(70,110,180,0.3)" : "rgba(70,110,180,0.18)";
            String detailsColor = isSelected ? "#99BBDD" : "#7799BB";

            if (isMaxLevel) {
                rows.append(String.format("""
                    <button id="%s" class="custom-button"
                            data-hyui-default-bg="%s"
                            data-hyui-hovered-bg="%s"
                            data-hyui-pressed-bg="%s"
                            style="layout-mode: Left; anchor-height: 72; padding: 0; overflow: hidden;">
                        <div style="anchor-width: %d; anchor-height: 72; background-color: #FFD700;"></div>
                        <div style="layout-mode: Top; flex-weight: 1; padding-left: 10; padding-top: 10; padding-bottom: 8; overflow: hidden;">
                            <p style="color: %s; font-weight: bold; font-size: 15;">%s%s</p>
                            <p style="color: #FFD700; font-size: 12; padding-top: 3;">MAX LEVEL - Mastered</p>
                            <div style="layout-mode: Left; anchor-height: 8; padding-top: 4; overflow: hidden; background-color: rgba(255,255,255,0.06);">
                                <div style="flex-weight: 1; anchor-height: 8; background-color: #FFD700;"></div>
                            </div>
                        </div>
                        <div style="layout-mode: Top; anchor-width: 100; padding-top: 12; padding-right: 10;">
                            <p style="color: #FFD700; font-size: 13; font-weight: bold;">MAX</p>
                            <div style="background-color: %s; padding: 3; padding-left: 8; padding-right: 8; padding-top: 5;">
                                <p style="color: %s; font-size: 10; font-weight: bold;">DETAILS</p>
                            </div>
                        </div>
                    </button>
                    <div style="anchor-height: 8;"></div>
                    """,
                        skillId,
                        bgDefault, bgHovered, bgPressed,
                        accentWidth,
                        type.getColor(), type.getDisplayName(), prestigeStars,
                        detailsBg, detailsColor
                ));
            } else {
                int progressPercent = xpNeeded > 0 ? (int) ((double) xp / xpNeeded * 100) : 100;

                rows.append(String.format("""
                    <button id="%s" class="custom-button"
                            data-hyui-default-bg="%s"
                            data-hyui-hovered-bg="%s"
                            data-hyui-pressed-bg="%s"
                            style="layout-mode: Left; anchor-height: 72; padding: 0; overflow: hidden;">
                        <div style="anchor-width: %d; anchor-height: 72; background-color: %s;"></div>
                        <div style="layout-mode: Top; flex-weight: 1; padding-left: 10; padding-top: 10; padding-bottom: 8; overflow: hidden;">
                            <p style="color: %s; font-weight: bold; font-size: 15;">%s%s</p>
                            <p style="color: #888888; font-size: 12; padding-top: 3;">%d / %d XP (%d%%)</p>
                            <div style="layout-mode: Left; anchor-height: 8; padding-top: 4; overflow: hidden; background-color: rgba(255,255,255,0.06);">
                                <div style="flex-weight: %d; anchor-height: 8; background-color: %s;"></div>
                                <div style="flex-weight: %d; anchor-height: 8;"></div>
                            </div>
                        </div>
                        <div style="layout-mode: Top; anchor-width: 100; padding-top: 12; padding-right: 10;">
                            <p style="color: #AAAAAA; font-size: 13; font-weight: bold;">Lv %d</p>
                            <div style="background-color: %s; padding: 3; padding-left: 8; padding-right: 8; padding-top: 5;">
                                <p style="color: %s; font-size: 10; font-weight: bold;">DETAILS</p>
                            </div>
                        </div>
                    </button>
                    <div style="anchor-height: 8;"></div>
                    """,
                        skillId,
                        bgDefault, bgHovered, bgPressed,
                        accentWidth, type.getColor(),
                        type.getColor(), type.getDisplayName(), prestigeStars,
                        xp, xpNeeded, progressPercent,
                        progressPercent, type.getColor(), (100 - progressPercent),
                        level,
                        detailsBg, detailsColor
                ));
            }
        }

        String html = String.format("""
            <style>
                .skills-container { anchor-width: 560; anchor-height: 750; }

                @RowEvenBg       { background-color: rgba(18, 18, 28, 0.7); }
                @RowOddBg        { background-color: rgba(25, 25, 36, 0.7); }

                @RowHoveredBg    { background-color: rgba(40, 40, 60, 0.85); }
                @RowPressedBg    { background-color: rgba(50, 50, 75, 0.9); }

                @RowSelDefaultBg { background-color: rgba(35, 35, 55, 0.85); }
                @RowSelHoveredBg { background-color: rgba(50, 50, 75, 0.9); }
                @RowSelPressedBg { background-color: rgba(60, 60, 90, 0.95); }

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
                                    data-hyui-default-bg="@TabActiveBg"
                                    data-hyui-hovered-bg="@TabActiveHoveredBg"
                                    data-hyui-pressed-bg="@TabActivePressedBg"
                                    style="flex-weight: 1; anchor-height: 30;">
                                <p style="color: #FFFFFF; font-weight: bold; font-size: 13;">Skills</p>
                            </button>
                            <div style="anchor-width: 4;"></div>
                            <button id="tab-prestige" class="custom-button"
                                    data-hyui-default-bg="@TabInactiveBg"
                                    data-hyui-hovered-bg="@TabInactiveHoveredBg"
                                    data-hyui-pressed-bg="@TabInactivePressedBg"
                                    style="flex-weight: 1; anchor-height: 30;">
                                <p style="color: #AAAAAA; font-size: 13;">Prestige</p>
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

        for (SkillType type : SkillType.values()) {
            final SkillType skillType = type;
            page = page.addEventListener(skillType.name().toLowerCase(),
                    CustomUIEventBindingType.Activating, (data, ctx) -> {
                        SkillDetailPage.open(playerRef, store, playerManager, levelService, prestigeService, skillType);
                    });
        }

        page = page.addEventListener("tab-prestige",
                CustomUIEventBindingType.Activating, (data, ctx) -> {
                    PrestigePage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        page = page.addEventListener("tab-quests",
                CustomUIEventBindingType.Activating, (data, ctx) -> {
                    QuestsPage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        page = page.addEventListener("tab-milestones",
                CustomUIEventBindingType.Activating, (data, ctx) -> {
                    MilestonesPage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        page.open(store);
    }
}
