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
import org.hytalehq.skillsplugin.quest.QuestDef;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.xp.SkillLevelService;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class QuestsPage {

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
            int actions = skill.getActionCount();
            int tier = skill.getQuestTier();
            boolean allComplete = tier >= QuestDef.MAX_TIER;
            boolean isEvenRow = (type.ordinal() % 2 == 0);
            String bgDefault = isEvenRow ? "rgba(18, 18, 28, 0.7)" : "rgba(25, 25, 36, 0.7)";

            if (allComplete) {
                rows.append(String.format("""
                    <div style="layout-mode: Left; anchor-height: 64; padding: 0; overflow: hidden; background-color: %s;">
                        <div style="anchor-width: 4; anchor-height: 64; background-color: #FFD700;"></div>
                        <div style="layout-mode: Top; flex-weight: 1; padding-left: 10; padding-top: 12;">
                            <p style="color: %s; font-weight: bold; font-size: 14;">%s</p>
                            <p style="color: #FFD700; font-size: 12; padding-top: 3;">ALL QUESTS COMPLETE!</p>
                        </div>
                        <div style="layout-mode: Top; anchor-width: 90; padding-top: 16; padding-right: 10;">
                            <p style="color: #FFD700; font-size: 12; font-weight: bold;">8 / 8</p>
                        </div>
                    </div>
                    <div style="anchor-height: 4;"></div>
                    """,
                        bgDefault,
                        type.getColor(), type.getDisplayName()
                ));
            } else {

                int nextTierIndex = tier;
                int required = QuestDef.getRequiredActions(nextTierIndex);
                int xpReward = QuestDef.getXPReward(nextTierIndex);
                int itemQty = QuestDef.getItemQuantity(nextTierIndex);
                String itemId = QuestDef.getItemReward(type);
                String description = QuestDef.getDescription(type, nextTierIndex);
                int displayTier = tier + 1;

                int progressPercent = required > 0 ? Math.min(100, (int) ((double) actions / required * 100)) : 0;
                int progressWeight = Math.max(1, progressPercent);
                int remainingWeight = Math.max(1, 100 - progressPercent);

                rows.append(String.format("""
                    <div style="layout-mode: Left; anchor-height: 82; padding: 0; overflow: hidden; background-color: %s;">
                        <div style="anchor-width: 4; anchor-height: 82; background-color: %s;"></div>
                        <div style="layout-mode: Top; flex-weight: 1; padding-left: 10; padding-top: 6; overflow: hidden;">
                            <p style="color: %s; font-weight: bold; font-size: 14;">%s</p>
                            <p style="color: #CCCCCC; font-size: 11; padding-top: 2;">Tier %d: %s</p>
                            <div style="layout-mode: Left; anchor-height: 8; padding-top: 4; overflow: hidden; background-color: rgba(255,255,255,0.06);">
                                <div style="flex-weight: %d; anchor-height: 8; background-color: %s;"></div>
                                <div style="flex-weight: %d; anchor-height: 8;"></div>
                            </div>
                            <p style="color: #888888; font-size: 10; padding-top: 2;">%d / %d (%d%%)</p>
                        </div>
                        <div style="layout-mode: Top; anchor-width: 100; padding-top: 8; padding-right: 8;">
                            <p style="color: #FFD700; font-size: 12; font-weight: bold;">Tier %d / 8</p>
                            <p style="color: #55FF55; font-size: 10; padding-top: 3;">+%d XP</p>
                            <p style="color: #55FFFF; font-size: 10; padding-top: 1;">+%dx %s</p>
                        </div>
                    </div>
                    <div style="anchor-height: 4;"></div>
                    """,
                        bgDefault,
                        type.getColor(),
                        type.getColor(), type.getDisplayName(),
                        displayTier, description,
                        progressWeight, type.getColor(), remainingWeight,
                        actions, required, progressPercent,
                        displayTier,
                        xpReward,
                        itemQty, itemId
                ));
            }
        }

        rows.append("""
            <div style="anchor-height: 12;"></div>
            <p style="color: #FFD700; font-weight: bold; font-size: 13;">Quest Info:</p>
            <div style="anchor-height: 4;"></div>
            <p style="color: #55FF55; font-size: 11;">Complete quests to earn bonus XP and items</p>
            <p style="color: #55FFFF; font-size: 11;">Quests get harder with each tier</p>
            <p style="color: #FF5555; font-size: 11;">Quest progress resets on prestige</p>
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
                                    data-hyui-default-bg="@TabInactiveBg"
                                    data-hyui-hovered-bg="@TabInactiveHoveredBg"
                                    data-hyui-pressed-bg="@TabInactivePressedBg"
                                    style="flex-weight: 1; anchor-height: 30;">
                                <p style="color: #AAAAAA; font-size: 13;">Prestige</p>
                            </button>
                            <div style="anchor-width: 4;"></div>
                            <button id="tab-quests" class="custom-button"
                                    data-hyui-default-bg="@TabActiveBg"
                                    data-hyui-hovered-bg="@TabActiveHoveredBg"
                                    data-hyui-pressed-bg="@TabActivePressedBg"
                                    style="flex-weight: 1; anchor-height: 30;">
                                <p style="color: #FFFFFF; font-weight: bold; font-size: 13;">Quests</p>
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

        page = page.addEventListener("tab-prestige",
                CustomUIEventBindingType.Activating, (data, ctx) -> {
                    PrestigePage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        page = page.addEventListener("tab-milestones",
                CustomUIEventBindingType.Activating, (data, ctx) -> {
                    MilestonesPage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        page.open(store);
    }
}
