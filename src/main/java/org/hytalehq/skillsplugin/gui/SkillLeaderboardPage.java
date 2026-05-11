package org.hytalehq.skillsplugin.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.skillsplugin.player.SkillPlayer;
import org.hytalehq.skillsplugin.player.SkillPlayerManager;
import org.hytalehq.skillsplugin.skill.Skill;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SkillLeaderboardPage {

    public static void open(@NotNull PlayerRef playerRef,
                            @NotNull Store<EntityStore> store,
                            @NotNull SkillPlayerManager playerManager,
                            @NotNull SkillType skillType) {

        List<SkillPlayer> topPlayers = playerManager.getTopPlayers(skillType, 10);

        StringBuilder rows = new StringBuilder();
        int rank = 1;
        for (SkillPlayer player : topPlayers) {
            Skill skill = player.getSkill(skillType);
            int level = skill.getLevel();
            long totalXP = skill.getTotalXP();
            String color = rank <= 3 ? "#FFD700" : "#FFFFFF";
            String rankColor = switch (rank) {
                case 1 -> "#FFD700";
                case 2 -> "#C0C0C0";
                case 3 -> "#CD7F32";
                default -> "#AAAAAA";
            };

            rows.append(String.format("""
                <div style="layout-mode: Left; anchor-height: 28; padding: 4;">
                    <p style="color: %s; font-weight: bold; font-size: 14; anchor-width: 30;">#%d</p>
                    <p style="color: %s; font-size: 14; anchor-width: 160;">%s</p>
                    <p style="color: #FFFF55; font-size: 13; anchor-width: 70;">Lv %d</p>
                    <p style="color: #55FFFF; font-size: 12;">%d XP</p>
                </div>
                """, rankColor, rank, color, player.getUsername(), level, totalXP));
            rank++;
        }

        if (topPlayers.isEmpty()) {
            rows.append("""
                <p style="color: #AAAAAA; font-size: 13; padding: 20;">No players found.</p>
                """);
        }

        String html = String.format("""
            <style>
                .lb-container { anchor-width: 440; anchor-height: 380; }
            </style>
            <div class="page-overlay">
                <div class="decorated-container lb-container" data-hyui-title="%s Leaderboard">
                    <div class="container-contents" style="layout-mode: TopScrolling;">
                        <div style="layout-mode: Top; padding: 10;">
                            %s
                        </div>
                    </div>
                </div>
            </div>
            """, skillType.getDisplayName(), rows.toString());

        PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(html)
                .open(store);
    }
}
