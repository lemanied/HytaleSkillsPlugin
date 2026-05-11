package org.hytalehq.skillsplugin.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.BreakBlockEvent;
import com.hypixel.hytale.server.core.inventory.Inventory;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.skillsplugin.config.SkillsConfig;
import org.hytalehq.skillsplugin.quest.QuestService;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.skill.ability.AbilityResult;
import org.hytalehq.skillsplugin.xp.SkillXPService;
import com.hypixel.hytale.math.vector.Vector3i;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.farming.FarmingData;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.farming.FarmingStageData;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BlockBreakSkillSystem extends EntityEventSystem<EntityStore, BreakBlockEvent> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final long CROP_MIN_AGE_MS = 15L * 1000;

    private static final Pattern FARMING_STAGE_PATTERN =
            Pattern.compile("^\\*?.*_state_definitions_stage(\\d+)$");

    private static final Map<String, String> ORE_TO_SMELTED = Map.ofEntries(
            Map.entry("iron_ore", "Ingredient_Bar_Iron"),
            Map.entry("gold_ore", "Ingredient_Bar_Gold"),
            Map.entry("copper_ore", "Ingredient_Bar_Copper"),
            Map.entry("silver_ore", "Ingredient_Bar_Silver"),
            Map.entry("cobalt_ore", "Ingredient_Bar_Cobalt"),
            Map.entry("mythril_ore", "Ingredient_Bar_Mithril"),
            Map.entry("tin_ore", "Ingredient_Bar_Tin")
    );

    private final SkillXPService xpService;
    private final SkillsConfig config;
    private final PlacedBlockTracker blockTracker;
    private final QuestService questService;

    public BlockBreakSkillSystem(@NotNull SkillXPService xpService, @NotNull SkillsConfig config,
                                  @NotNull PlacedBlockTracker blockTracker,
                                  @NotNull QuestService questService) {
        super(BreakBlockEvent.class);
        this.xpService = xpService;
        this.config = config;
        this.blockTracker = blockTracker;
        this.questService = questService;
    }

    @Override
    @Nonnull
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }

    @Override
    public void handle(int index,
                       @Nonnull ArchetypeChunk<EntityStore> chunk,
                       @Nonnull Store<EntityStore> store,
                       @Nonnull CommandBuffer<EntityStore> buffer,
                       @Nonnull BreakBlockEvent event) {

        if (event.isCancelled()) return;

        try {
            Ref<EntityStore> entityRef = chunk.getReferenceTo(index);
            if (entityRef == null || !entityRef.isValid()) return;

            PlayerRef playerRef = store.getComponent(entityRef, PlayerRef.getComponentType());
            if (playerRef == null) return;

            UUID uuid = playerRef.getUuid();
            String blockTypeName = event.getBlockType().getId().toLowerCase();

            SkillType skillType = classifyBlock(blockTypeName);
            if (skillType == null) return;

            Vector3i pos = event.getTargetBlock();

            if (skillType == SkillType.FARMER) {

                if (!isCropMature(blockTypeName, event)) {
                    return;
                }

                if (blockTracker.isRecentlyPlaced(pos.x, pos.y, pos.z, CROP_MIN_AGE_MS)) {
                    LOGGER.atInfo().log("Farmer XP denied (recently planted): id='" + blockTypeName + "'");
                    return;
                }
            } else {

                if (blockTracker.checkAndRemove(pos.x, pos.y, pos.z)) {
                    return;
                }
            }

            int xpAmount = getXPForSkill(skillType);

            SkillXPService.MessageCallback callback = message -> playerRef.sendMessage(message);

            xpService.awardXP(uuid, skillType, xpAmount, callback);

            questService.recordAction(uuid, skillType, callback,
                    (itemId, quantity) -> giveItem(store, entityRef, itemId, quantity));

            checkAbilities(uuid, skillType, callback, store, entityRef, event);

        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("Error processing block break event for skills");
        }
    }

    private SkillType classifyBlock(@NotNull String blockTypeName) {

        if (blockTypeName.contains("crop") || blockTypeName.contains("wheat") ||
                blockTypeName.contains("carrot") || blockTypeName.contains("potato") ||
                blockTypeName.contains("beet") || blockTypeName.contains("melon") ||
                blockTypeName.contains("pumpkin") || blockTypeName.contains("berry") ||
                blockTypeName.contains("farm") || blockTypeName.contains("harvest")) {
            return SkillType.FARMER;
        }

        if (blockTypeName.contains("log") || blockTypeName.contains("wood") ||
                blockTypeName.contains("trunk") || blockTypeName.contains("bark") ||
                blockTypeName.contains("tree")) {
            return SkillType.LUMBERJACK;
        }

        if (blockTypeName.contains("ore") || blockTypeName.contains("mineral") ||
                blockTypeName.contains("gem") || blockTypeName.contains("crystal")) {
            return SkillType.MINER;
        }

        return null;
    }

    private int getXPForSkill(@NotNull SkillType skillType) {
        return switch (skillType) {
            case FARMER -> config.getFarmerXP();
            case LUMBERJACK -> config.getLumberjackXP();
            case MINER -> config.getMinerXP();
            default -> 0;
        };
    }

    private void checkAbilities(@NotNull UUID uuid, @NotNull SkillType skillType,
                                @NotNull SkillXPService.MessageCallback callback,
                                @NotNull Store<EntityStore> store,
                                @NotNull Ref<EntityStore> entityRef,
                                @NotNull BreakBlockEvent event) {
        switch (skillType) {
            case FARMER -> {
                AbilityResult fortune = xpService.checkAbility(uuid, "farmers_fortune");
                if (fortune.triggered()) {
                    callback.sendMessage(
                            com.hypixel.hytale.server.core.Message.raw("Farmer's Fortune activated! Extra crops dropped.")
                                    .color(new java.awt.Color(85, 255, 85))
                    );
                    String blockId = event.getBlockType().getId();
                    giveItem(store, entityRef, blockId, 1);
                }

                AbilityResult goldenHarvest = xpService.checkAbility(uuid, "golden_harvest");
                if (goldenHarvest.triggered()) {
                    callback.sendMessage(
                            com.hypixel.hytale.server.core.Message.raw("Golden Harvest! Double crops harvested!")
                                    .color(new java.awt.Color(255, 215, 0)).bold(true)
                    );
                    String blockId = event.getBlockType().getId();
                    giveItem(store, entityRef, blockId, 1);
                }
            }
            case LUMBERJACK -> {
                AbilityResult chainChop = xpService.checkAbility(uuid, "chain_chop");
                if (chainChop.triggered()) {

                    String blockId = event.getBlockType().getId();
                    int extraLogs = 2 + ThreadLocalRandom.current().nextInt(3);
                    callback.sendMessage(
                            com.hypixel.hytale.server.core.Message.join(
                                    com.hypixel.hytale.server.core.Message.raw("Chain Chop! ").color(new java.awt.Color(85, 255, 85)),
                                    com.hypixel.hytale.server.core.Message.raw("+" + extraLogs + " extra logs").color(new java.awt.Color(222, 184, 135))
                            )
                    );
                    giveItem(store, entityRef, blockId, extraLogs);
                    xpService.awardXP(uuid, SkillType.LUMBERJACK, config.getLumberjackXP() * extraLogs, callback);
                }

                AbilityResult naturesGift = xpService.checkAbility(uuid, "natures_gift");
                if (naturesGift.triggered()) {
                    int bonusXP = config.getNaturesGiftMinCoins() +
                            ThreadLocalRandom.current().nextInt(
                                    config.getNaturesGiftMaxCoins() - config.getNaturesGiftMinCoins() + 1);
                    callback.sendMessage(
                            com.hypixel.hytale.server.core.Message.join(
                                    com.hypixel.hytale.server.core.Message.raw("Nature's Gift! ").color(new java.awt.Color(85, 255, 85)),
                                    com.hypixel.hytale.server.core.Message.raw("+" + bonusXP + " bonus XP").color(new java.awt.Color(255, 215, 0))
                            )
                    );
                    xpService.awardXP(uuid, SkillType.LUMBERJACK, bonusXP, callback);
                }
            }
            case MINER -> {
                String blockTypeName = event.getBlockType().getId().toLowerCase();
                String blockId = event.getBlockType().getId();
                LOGGER.atInfo().log("Miner block: raw='" + blockId + "' lower='" + blockTypeName + "'");

                AbilityResult autoSmelt = xpService.checkAbility(uuid, "auto_smelter");
                if (autoSmelt.triggered()) {
                    String smeltedItem = null;
                    for (Map.Entry<String, String> entry : ORE_TO_SMELTED.entrySet()) {
                        if (blockTypeName.contains(entry.getKey())) {
                            smeltedItem = entry.getValue();
                            break;
                        }
                    }
                    if (smeltedItem != null) {
                        callback.sendMessage(
                                com.hypixel.hytale.server.core.Message.raw("Auto Smelter activated! Ore automatically smelted.")
                                        .color(new java.awt.Color(255, 165, 0))
                        );
                        giveItem(store, entityRef, smeltedItem, 1);
                    } else {

                        LOGGER.atInfo().log("Auto Smelter: no smelting match for '" + blockTypeName + "', giving extra ore");
                        callback.sendMessage(
                                com.hypixel.hytale.server.core.Message.raw("Auto Smelter activated! Extra ore received.")
                                        .color(new java.awt.Color(255, 165, 0))
                        );
                        giveItem(store, entityRef, blockId, 1);
                    }
                }

                AbilityResult minersLuck = xpService.checkAbility(uuid, "miners_luck");
                if (minersLuck.triggered()) {
                    callback.sendMessage(
                            com.hypixel.hytale.server.core.Message.raw("Miner's Luck! Extra ore received.")
                                    .color(new java.awt.Color(85, 255, 255))
                    );
                    giveItem(store, entityRef, blockId, 1);
                }
            }
            default -> {}
        }
    }

    private boolean isCropMature(@NotNull String blockTypeName, @NotNull BreakBlockEvent event) {
        int currentStage = extractFarmingStage(blockTypeName);
        int totalStages = getTotalFarmingStages(event);

        if (totalStages <= 0) {

            return true;
        }

        boolean mature = currentStage >= totalStages - 1;
        if (!mature) {
            LOGGER.atInfo().log("Farmer XP denied (not mature): id='" + blockTypeName +
                    "' stage=" + currentStage + "/" + totalStages);
        }
        return mature;
    }

    private int getTotalFarmingStages(@NotNull BreakBlockEvent event) {
        try {

            FarmingData farmingData = event.getBlockType().getFarming();

            if (farmingData == null) {
                String baseName = extractBaseCropName(event.getBlockType().getId());
                BlockType baseType = BlockType.getAssetMap().getAsset(baseName);
                if (baseType != null && !baseType.isUnknown()) {
                    farmingData = baseType.getFarming();
                }
            }

            if (farmingData != null) {
                String startingSet = farmingData.getStartingStageSet();
                if (startingSet != null) {
                    Map<String, FarmingStageData[]> stages = farmingData.getStages();
                    if (stages != null) {
                        FarmingStageData[] stageArray = stages.get(startingSet);
                        if (stageArray != null) {
                            return stageArray.length;
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("Failed to get farming stage count");
        }
        return -1;
    }

    private static int extractFarmingStage(@NotNull String blockTypeName) {
        Matcher matcher = FARMING_STAGE_PATTERN.matcher(blockTypeName);
        if (matcher.matches()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    private static String extractBaseCropName(@NotNull String blockTypeId) {
        String name = blockTypeId;
        if (name.startsWith("*")) {
            name = name.substring(1);
        }
        int idx = name.indexOf("_state_definitions_stage");
        if (idx >= 0) {
            name = name.substring(0, idx);
        }
        return name;
    }

    private void giveItem(@NotNull Store<EntityStore> store, @NotNull Ref<EntityStore> entityRef,
                          @NotNull String itemId, int quantity) {
        try {
            Player player = store.getComponent(entityRef, Player.getComponentType());
            if (player == null) return;
            Inventory inventory = player.getInventory();
            if (inventory == null) return;
            ItemStackTransaction tx = inventory.getCombinedHotbarFirst().addItemStack(new ItemStack(itemId, quantity));
            if (tx.succeeded()) {
                player.sendInventory();
            } else {
                LOGGER.atWarning().log("Failed to give item " + itemId + " x" + quantity);
            }
        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("Error giving item to player");
        }
    }
}
