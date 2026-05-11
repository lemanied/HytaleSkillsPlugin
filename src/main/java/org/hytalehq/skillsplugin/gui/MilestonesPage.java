package org.hytalehq.skillsplugin.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.skillsplugin.milestone.AchievementDef;
import org.hytalehq.skillsplugin.player.SkillPlayer;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.prestige.PrestigeService;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.xp.SkillLevelService;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;

public class MilestonesPage {

    private static final String[] CATEGORIES = {"Leveling", "Prestige", "Quests", "XP", "Ultimate"};
    private static final String[] CATEGORY_COLORS = {"#55FF55", "#FFD700", "#55FFFF", "#FF55FF", "#FF5555"};

    public static void open(@NotNull PlayerRef playerRef,
                            @NotNull Store<EntityStore> store,
                            @NotNull SkillPlayerManager playerManager,
                            @NotNull SkillLevelService levelService,
                            @NotNull PrestigeService prestigeService) {

        UUID uuid = playerRef.getUuid();
        SkillPlayer player = playerManager.getPlayer(uuid).orElse(null);
        Map<SkillType, Skill> skills = player != null ? player.getAllSkills() : null;

        int unlocked = 0;
        for (AchievementDef def : AchievementDef.values()) {
            if (skills != null && def.isUnlocked(skills)) {
                unlocked++;
            }
        }

        StringBuilder rows = new StringBuilder();

        rows.append(String.format("""
            <div style="layout-mode: Top; padding-bottom: 8;">
                <p style="color: #FFD700; font-weight: bold; font-size: 15;">%d / %d Milestones Unlocked</p>
                <div style="layout-mode: Left; anchor-height: 10; padding-top: 4; overflow: hidden; background-color: rgba(255,255,255,0.06);">
                    <div style="flex-weight: %d; anchor-height: 10; background-color: #FFD700;"></div>
                    <div style="flex-weight: %d; anchor-height: 10;"></div>
                </div>
            </div>
            """,
                unlocked, AchievementDef.COUNT,
                Math.max(1, unlocked), Math.max(1, AchievementDef.COUNT - unlocked)
        ));

        for (int ci = 0; ci < CATEGORIES.length; ci++) {
            String category = CATEGORIES[ci];
            String categoryColor = CATEGORY_COLORS[ci];

            rows.append(String.format("""
                <div style="anchor-height: 8;"></div>
                <p style="color: %s; font-weight: bold; font-size: 13;">%s</p>
                <div style="anchor-height: 4;"></div>
                """, categoryColor, category));

            int rowIndex = 0;
            for (AchievementDef def : AchievementDef.values()) {
                if (!def.getCategory().equals(category)) continue;

                boolean isUnlocked = skills != null && def.isUnlocked(skills);
                boolean isEvenRow = (rowIndex % 2 == 0);
                String bgColor = isEvenRow ? "rgba(18, 18, 28, 0.7)" : "rgba(25, 25, 36, 0.7)";
                String nameColor = isUnlocked ? "#FFFFFF" : "#555555";
                String descColor = isUnlocked ? "#AAAAAA" : "#444444";
                String accentColor = isUnlocked ? categoryColor : "#333333";
                String statusText = isUnlocked ? "DONE" : "";
                String statusColor = isUnlocked ? "#FFD700" : "#555555";

                rows.append(String.format("""
                    <div style="layout-mode: Left; anchor-height: 48; padding: 0; overflow: hidden; background-color: %s;">
                        <div style="anchor-width: 4; anchor-height: 48; background-color: %s;"></div>
                        <div style="layout-mode: Top; flex-weight: 1; padding-left: 10; padding-top: 8;">
                            <p style="color: %s; font-weight: bold; font-size: 13;">%s</p>
                            <p style="color: %s; font-size: 11; padding-top: 2;">%s</p>
                        </div>
                        <div style="padding: 8; padding-right: 12; anchor-width: 60;">
                            <p style="color: %s; font-size: 12; font-weight: bold;">%s</p>
                        </div>
                    </div>
                    <div style="anchor-height: 3;"></div>
                    """,
                        bgColor,
                        accentColor,
                        nameColor, def.getDisplayName(),
                        descColor, def.getDescription(),
                        statusColor, statusText
                ));
                rowIndex++;
            }
        }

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
                                    data-hyui-default-bg="@TabActiveBg"
                                    data-hyui-hovered-bg="@TabActiveHoveredBg"
                                    data-hyui-pressed-bg="@TabActivePressedBg"
                                    style="flex-weight: 1; anchor-height: 30;">
                                <p style="color: #FFFFFF; font-weight: bold; font-size: 13;">Milestones</p>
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

        page = page.addEventListener("tab-prestige",
                CustomUIEventBindingType.Activating, (data, ctx) -> {
                    PrestigePage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        page = page.addEventListener("tab-quests",
                CustomUIEventBindingType.Activating, (data, ctx) -> {
                    QuestsPage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        page.open(store);
    }
}
