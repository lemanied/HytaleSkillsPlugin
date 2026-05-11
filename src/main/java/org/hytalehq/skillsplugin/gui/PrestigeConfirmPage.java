package org.hytalehq.skillsplugin.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.skillsplugin.milestone.AchievementChecker;
import org.hytalehq.skillsplugin.player.SkillPlayer;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.prestige.PrestigeService;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.xp.SkillLevelService;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;

public class PrestigeConfirmPage {

    public static void open(@NotNull PlayerRef playerRef,
                            @NotNull Store<EntityStore> store,
                            @NotNull SkillPlayerManager playerManager,
                            @NotNull SkillLevelService levelService,
                            @NotNull PrestigeService prestigeService,
                            @NotNull SkillType skillType) {

        SkillPlayer player = playerManager.getPlayer(playerRef.getUuid()).orElse(null);
        int currentPrestige = player != null ? player.getSkill(skillType).getPrestige() : 0;
        int nextPrestige = currentPrestige + 1;

        String html = String.format("""
            <style>
                .confirm-container { anchor-width: 350; anchor-height: 280; }
                @ConfirmBg       { background-color: rgba(30, 120, 30, 0.3); }
                @ConfirmHoveredBg { background-color: rgba(40, 150, 40, 0.5); }
                @ConfirmPressedBg { background-color: rgba(50, 180, 50, 0.7); }
                @CancelBg        { background-color: rgba(120, 30, 30, 0.3); }
                @CancelHoveredBg  { background-color: rgba(150, 40, 40, 0.5); }
                @CancelPressedBg  { background-color: rgba(180, 50, 50, 0.7); }
            </style>
            <div class="page-overlay">
                <div class="decorated-container confirm-container" data-hyui-title="Confirm Prestige">
                    <div class="container-contents" style="layout-mode: Top; padding: 15;">
                        <p style="color: #FFD700; font-weight: bold; font-size: 16;">Prestige %s?</p>
                        <div style="anchor-height: 10;"></div>
                        <p style="color: #FFFFFF; font-size: 12;">This will reset your %s level to 1.</p>
                        <p style="color: #FFFFFF; font-size: 12;">Your total XP will be preserved.</p>
                        <div style="anchor-height: 10;"></div>
                        <p style="color: #FFD700; font-size: 13; font-weight: bold;">Prestige %d \u2192 %d</p>
                        <div style="anchor-height: 4;"></div>
                        <p style="color: #55FF55; font-size: 11;">+%d%% XP gain</p>
                        <p style="color: #55FFFF; font-size: 11;">+%d%% ability power</p>
                        <div style="anchor-height: 15;"></div>
                        <div style="layout-mode: Left;">
                            <button id="confirm-yes" class="custom-button"
                                    data-hyui-default-bg="@ConfirmBg"
                                    data-hyui-hovered-bg="@ConfirmHoveredBg"
                                    data-hyui-pressed-bg="@ConfirmPressedBg"
                                    style="flex-weight: 1; anchor-height: 36;">
                                <p style="color: #55FF55; font-weight: bold; font-size: 13;">CONFIRM</p>
                            </button>
                            <div style="anchor-width: 10;"></div>
                            <button id="confirm-no" class="custom-button"
                                    data-hyui-default-bg="@CancelBg"
                                    data-hyui-hovered-bg="@CancelHoveredBg"
                                    data-hyui-pressed-bg="@CancelPressedBg"
                                    style="flex-weight: 1; anchor-height: 36;">
                                <p style="color: #FF5555; font-weight: bold; font-size: 13;">CANCEL</p>
                            </button>
                        </div>
                    </div>
                </div>
            </div>
            """,
                skillType.getDisplayName(),
                skillType.getDisplayName(),
                currentPrestige, nextPrestige,
                nextPrestige * 10, nextPrestige * 5
        );

        PageBuilder page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html)
                .addEventListener("confirm-yes", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    boolean success = prestigeService.performPrestige(playerRef.getUuid(), skillType);
                    if (success) {
                        int newPrestige = currentPrestige + 1;
                        playerRef.sendMessage(Message.join(
                                Message.raw("PRESTIGE! ").color(new Color(255, 215, 0)).bold(true),
                                Message.raw(skillType.getDisplayName()).color(new Color(255, 165, 0)),
                                Message.raw(" is now Prestige " + newPrestige).color(new Color(255, 215, 0)),
                                Message.raw(" [P" + newPrestige + "]").color(new Color(255, 215, 0))
                        ));

                        AchievementChecker checker = prestigeService.getAchievementChecker();
                        if (checker != null) {
                            checker.checkAll(playerRef.getUuid(), msg -> playerRef.sendMessage(msg));
                        }
                    }
                    PrestigePage.open(playerRef, store, playerManager, levelService, prestigeService);
                })
                .addEventListener("confirm-no", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    PrestigePage.open(playerRef, store, playerManager, levelService, prestigeService);
                });

        page.open(store);
    }
}
