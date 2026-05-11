package org.hytalehq.skillsplugin.system;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.window.CraftRecipeAction;
import com.hypixel.hytale.protocol.packets.window.SendWindowAction;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.entity.effect.EffectControllerComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.Inventory;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.server.core.io.PacketHandler;
import com.hypixel.hytale.server.core.io.adapter.PacketAdapters;
import com.hypixel.hytale.server.core.io.adapter.PacketWatcher;
import com.hypixel.hytale.server.core.io.handlers.game.GamePacketHandler;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.skillsplugin.config.SkillsConfig;
import org.hytalehq.skillsplugin.quest.QuestService;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.skill.ability.AbilityResult;
import org.hytalehq.skillsplugin.xp.SkillXPService;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class CraftingSkillSystem {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final SkillXPService xpService;
    private final SkillsConfig config;
    private final QuestService questService;

    public CraftingSkillSystem(@NotNull SkillXPService xpService, @NotNull SkillsConfig config,
                                @NotNull QuestService questService) {
        this.xpService = xpService;
        this.config = config;
        this.questService = questService;
    }

    public void register() {
        PacketAdapters.registerInbound(new PacketWatcher() {
            @Override
            public void accept(PacketHandler handler, Packet packet) {
                if (packet instanceof SendWindowAction windowAction) {
                    if (windowAction.action instanceof CraftRecipeAction craftAction) {
                        handleCraftAction(handler, craftAction);
                    }
                }
            }
        });
        LOGGER.atInfo().log("CraftingSkillSystem: Registered packet watcher for crafting actions.");
    }

    private void handleCraftAction(@NotNull PacketHandler handler, @NotNull CraftRecipeAction craftAction) {
        try {
            if (!(handler instanceof GamePacketHandler gameHandler)) return;

            PlayerRef playerRef = gameHandler.getPlayerRef();
            if (playerRef == null) return;

            UUID uuid = playerRef.getUuid();
            String rawRecipeId = craftAction.recipeId != null ? craftAction.recipeId : "";
            String recipeId = rawRecipeId.toLowerCase();

            SkillType skillType = classifyRecipe(recipeId);
            int xpAmount = getXPForSkill(skillType);

            xpAmount *= Math.max(1, craftAction.quantity);

            SkillXPService.MessageCallback callback = message -> playerRef.sendMessage(message);

            xpService.awardXP(uuid, skillType, xpAmount, callback);

            int craftQuantity = Math.max(1, craftAction.quantity);
            for (int i = 0; i < craftQuantity; i++) {
                questService.recordAction(uuid, skillType, callback,
                        (itemId, qty) -> {
                            com.hypixel.hytale.server.core.universe.world.World world = getWorldForPlayer(playerRef);
                            if (world != null) {
                                world.execute(() -> giveQuestReward(playerRef, itemId, qty));
                            }
                        });
            }

            int quantity = Math.max(1, craftAction.quantity);
            checkAbilities(uuid, skillType, callback, playerRef, rawRecipeId, quantity);

            LOGGER.atInfo().log("Craft: " + playerRef.getUsername() + " crafted recipe=" + craftAction.recipeId +
                    " x" + craftAction.quantity + " -> " + skillType.getDisplayName() + " +" + xpAmount + " XP");

        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("Error processing craft packet for skills");
        }
    }

    private SkillType classifyRecipe(@NotNull String recipeId) {

        if (isAlchemist(recipeId)) return SkillType.ALCHEMIST;

        if (isBlacksmith(recipeId)) return SkillType.BLACKSMITH;

        return SkillType.CRAFTER;
    }

    private boolean isAlchemist(@NotNull String name) {
        return name.contains("potion") || name.contains("brew") ||
                name.contains("elixir") || name.contains("tonic") ||
                name.contains("flask") || name.contains("alchemy");
    }

    private boolean isBlacksmith(@NotNull String name) {
        return name.contains("armor") || name.contains("helmet") ||
                name.contains("chestplate") || name.contains("chest") ||
                name.contains("legging") || name.contains("legs") ||
                name.contains("boot") || name.contains("hands") ||
                name.contains("sword") || name.contains("axe") ||
                name.contains("bow") || name.contains("weapon") ||
                name.contains("shield") || name.contains("mace") ||
                name.contains("spear") || name.contains("dagger") ||
                name.contains("longsword") || name.contains("shortbow") ||
                name.contains("head") || name.contains("feet");
    }

    private int getXPForSkill(@NotNull SkillType skillType) {
        return switch (skillType) {
            case ALCHEMIST -> config.getAlchemistXP();
            case BLACKSMITH -> config.getBlacksmithXP();
            case CRAFTER -> config.getCrafterXP();
            default -> 0;
        };
    }

    private void checkAbilities(@NotNull UUID uuid, @NotNull SkillType skillType,
                                @NotNull SkillXPService.MessageCallback callback,
                                @NotNull PlayerRef playerRef, @NotNull String recipeId,
                                int craftCount) {
        switch (skillType) {
            case ALCHEMIST -> {
                AbilityResult doubleDistill = xpService.checkAbility(uuid, "double_distill");
                boolean ddTriggered = doubleDistill.triggered();
                AbilityResult potentBrew = xpService.checkAbility(uuid, "potent_brew");
                boolean pbTriggered = potentBrew.triggered();
                double pbDuration = pbTriggered ? xpService.getAbilityValue(uuid, "potent_brew") : 0;

                if (ddTriggered || pbTriggered) {

                    com.hypixel.hytale.server.core.universe.world.World world = getWorldForPlayer(playerRef);
                    if (world != null) {
                        world.execute(() -> {
                            if (ddTriggered) {
                                if (giveExtraItem(playerRef, recipeId, craftCount)) {
                                    callback.sendMessage(
                                            com.hypixel.hytale.server.core.Message.join(
                                                    com.hypixel.hytale.server.core.Message.raw("Double Distill! ").color(new java.awt.Color(170, 0, 170)),
                                                    com.hypixel.hytale.server.core.Message.raw("Brewed an extra potion!").color(new java.awt.Color(255, 85, 255))
                                            )
                                    );
                                } else {
                                    LOGGER.atWarning().log("Double Distill triggered but failed to give extra potion for recipe: " + recipeId);
                                }
                            }
                            if (pbTriggered) {
                                if (applyPotencyEffect(playerRef, (float) pbDuration)) {
                                    callback.sendMessage(
                                            com.hypixel.hytale.server.core.Message.join(
                                                    com.hypixel.hytale.server.core.Message.raw("Potent Brew! ").color(new java.awt.Color(170, 0, 170)),
                                                    com.hypixel.hytale.server.core.Message.raw("Enhanced potency for " + (int) pbDuration + "s").color(new java.awt.Color(255, 85, 255))
                                            )
                                    );
                                } else {
                                    LOGGER.atWarning().log("Potent Brew triggered but failed to apply effect");
                                }
                            }
                        });
                    } else {
                        LOGGER.atWarning().log("Could not get world for player to schedule ability effects");
                    }
                }
            }
            case BLACKSMITH -> {
                AbilityResult reinforced = xpService.checkAbility(uuid, "reinforced_crafting");
                boolean rcTriggered = reinforced.triggered();
                AbilityResult masterForge = xpService.checkAbility(uuid, "master_forging");
                boolean mfTriggered = masterForge.triggered();

                double rcBonus = rcTriggered ? xpService.getAbilityValue(uuid, "reinforced_crafting") * 0.10 : 0;
                double mfBonus = mfTriggered ? xpService.getAbilityValue(uuid, "master_forging") * 0.10 : 0;

                if (rcTriggered || mfTriggered) {
                    com.hypixel.hytale.server.core.universe.world.World world = getWorldForPlayer(playerRef);
                    if (world != null) {
                        world.execute(() -> {
                            if (rcTriggered) {
                                if (boostCraftedItemDurability(playerRef, recipeId, rcBonus)) {
                                    int pct = (int) (rcBonus * 100);
                                    callback.sendMessage(
                                            com.hypixel.hytale.server.core.Message.join(
                                                    com.hypixel.hytale.server.core.Message.raw("Reinforced Crafting! ").color(new java.awt.Color(255, 170, 0)),
                                                    com.hypixel.hytale.server.core.Message.raw("+" + pct + "% bonus durability!").color(new java.awt.Color(255, 255, 85))
                                            )
                                    );
                                } else {
                                    LOGGER.atWarning().log("Reinforced Crafting triggered but failed to boost durability for recipe: " + recipeId);
                                }
                            }
                            if (mfTriggered) {

                                if (giveExtraItem(playerRef, recipeId, craftCount)) {
                                    callback.sendMessage(
                                            com.hypixel.hytale.server.core.Message.join(
                                                    com.hypixel.hytale.server.core.Message.raw("Master Forging! ").color(new java.awt.Color(255, 215, 0)).bold(true),
                                                    com.hypixel.hytale.server.core.Message.raw("Forged a bonus item!").color(new java.awt.Color(255, 255, 85))
                                            )
                                    );
                                } else {
                                    LOGGER.atWarning().log("Master Forging triggered but failed to give extra item for recipe: " + recipeId);
                                }
                            }
                        });
                    } else {
                        LOGGER.atWarning().log("Could not get world for player to schedule Blacksmith ability effects");
                    }
                }
            }
            case CRAFTER -> {
                AbilityResult resourceful = xpService.checkAbility(uuid, "resourceful");
                boolean resTriggered = resourceful.triggered();
                AbilityResult efficient = xpService.checkAbility(uuid, "efficient_production");
                boolean effTriggered = efficient.triggered();

                if (resTriggered || effTriggered) {
                    com.hypixel.hytale.server.core.universe.world.World world = getWorldForPlayer(playerRef);
                    if (world != null) {
                        world.execute(() -> {
                            if (resTriggered) {
                                if (giveExtraItem(playerRef, recipeId, craftCount)) {
                                    callback.sendMessage(
                                            com.hypixel.hytale.server.core.Message.join(
                                                    com.hypixel.hytale.server.core.Message.raw("Resourceful! ").color(new java.awt.Color(85, 255, 85)),
                                                    com.hypixel.hytale.server.core.Message.raw("Saved materials — extra item crafted!").color(new java.awt.Color(170, 255, 170))
                                            )
                                    );
                                } else {
                                    LOGGER.atWarning().log("Resourceful triggered but failed to give extra item for recipe: " + recipeId);
                                }
                            }
                            if (effTriggered) {
                                if (giveExtraItem(playerRef, recipeId, craftCount)) {
                                    callback.sendMessage(
                                            com.hypixel.hytale.server.core.Message.join(
                                                    com.hypixel.hytale.server.core.Message.raw("Efficient Production! ").color(new java.awt.Color(85, 255, 255)),
                                                    com.hypixel.hytale.server.core.Message.raw("Double output crafted!").color(new java.awt.Color(170, 255, 255))
                                            )
                                    );
                                } else {
                                    LOGGER.atWarning().log("Efficient Production triggered but failed to give extra item for recipe: " + recipeId);
                                }
                            }
                        });
                    } else {
                        LOGGER.atWarning().log("Could not get world for player to schedule Crafter ability effects");
                    }
                }
            }
            default -> {}
        }
    }

    @org.jetbrains.annotations.Nullable
    private com.hypixel.hytale.server.core.universe.world.World getWorldForPlayer(@NotNull PlayerRef playerRef) {
        com.hypixel.hytale.server.core.universe.Universe universe =
                com.hypixel.hytale.server.core.universe.Universe.get();
        if (universe == null) return null;

        UUID worldUuid = playerRef.getWorldUuid();
        if (worldUuid == null) return null;

        return universe.getWorld(worldUuid);
    }

    @org.jetbrains.annotations.Nullable
    private com.hypixel.hytale.component.Store<EntityStore> getStoreForPlayer(@NotNull PlayerRef playerRef) {
        com.hypixel.hytale.server.core.universe.world.World world = getWorldForPlayer(playerRef);
        if (world == null) return null;

        com.hypixel.hytale.server.core.universe.world.storage.EntityStore entityStore = world.getEntityStore();
        if (entityStore == null) return null;

        return entityStore.getStore();
    }

    private String deriveItemIdFromRecipe(@NotNull String recipeId) {

        String itemId = recipeId.replaceAll("(?i)_Recipe_Generated_\\d+$", "");

        itemId = itemId.replaceAll("(?i)_Recipe$", "");
        return itemId;
    }

    private final java.util.concurrent.ConcurrentHashMap<String, ItemStack> recipeOutputCache = new java.util.concurrent.ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    private ItemStack getRecipeOutput(@NotNull String recipeId) {
        return recipeOutputCache.computeIfAbsent(recipeId, id -> {
            try {

                java.lang.reflect.Field registriesField =
                        com.hypixel.hytale.builtin.crafting.CraftingPlugin.class.getDeclaredField("registries");
                registriesField.setAccessible(true);
                java.util.Map<String, com.hypixel.hytale.builtin.crafting.BenchRecipeRegistry> registries =
                        (java.util.Map<String, com.hypixel.hytale.builtin.crafting.BenchRecipeRegistry>) registriesField.get(null);

                if (registries != null) {
                    for (com.hypixel.hytale.builtin.crafting.BenchRecipeRegistry registry : registries.values()) {
                        com.hypixel.hytale.server.core.asset.type.item.config.CraftingRecipe[] recipes = registry.getAllRecipes();
                        if (recipes == null) continue;

                        for (com.hypixel.hytale.server.core.asset.type.item.config.CraftingRecipe recipe : recipes) {
                            if (id.equals(recipe.getId())) {
                                java.util.List<ItemStack> outputs =
                                        com.hypixel.hytale.builtin.crafting.component.CraftingManager.getOutputItemStacks(recipe);
                                if (outputs != null && !outputs.isEmpty()) {
                                    ItemStack output = outputs.get(0);
                                    LOGGER.atInfo().log("Recipe cache: '" + id + "' -> item='" +
                                            output.getItemId() + "' qty=" + output.getQuantity());
                                    return output;
                                }
                            }
                        }
                    }
                }

                LOGGER.atInfo().log("Recipe cache: '" + id + "' not found in any registry, falling back to derived name");
            } catch (Exception e) {
                LOGGER.atWarning().withCause(e).log("Error looking up recipe output for: " + id);
            }

            return new ItemStack(deriveItemIdFromRecipe(id), 1);
        });
    }

    private boolean giveExtraItem(@NotNull PlayerRef playerRef, @NotNull String recipeId, int craftCount) {
        try {
            com.hypixel.hytale.component.Store<EntityStore> store = getStoreForPlayer(playerRef);
            if (store == null) {
                LOGGER.atWarning().log("giveExtraItem: could not get entity store");
                return false;
            }

            com.hypixel.hytale.component.Ref<EntityStore> entityRef = playerRef.getReference();
            if (entityRef == null || !entityRef.isValid()) {
                LOGGER.atWarning().log("giveExtraItem: invalid player entity ref");
                return false;
            }

            Player player = store.getComponent(entityRef, Player.getComponentType());
            if (player == null) {
                LOGGER.atWarning().log("giveExtraItem: could not get Player component");
                return false;
            }

            Inventory inventory = player.getInventory();
            if (inventory == null) {
                LOGGER.atWarning().log("giveExtraItem: player has no inventory");
                return false;
            }

            ItemStack recipeOutput = getRecipeOutput(recipeId);
            String itemId = recipeOutput != null ? recipeOutput.getItemId() : deriveItemIdFromRecipe(recipeId);
            int perCraftQty = recipeOutput != null ? recipeOutput.getQuantity() : 1;
            int totalQty = perCraftQty * craftCount;

            LOGGER.atInfo().log("giveExtraItem: recipe='" + recipeId + "' item='" + itemId +
                    "' perCraft=" + perCraftQty + " x" + craftCount + " = " + totalQty);

            ItemStackTransaction tx = inventory.getCombinedHotbarFirst().addItemStack(new ItemStack(itemId, totalQty));
            if (tx.succeeded()) {
                player.sendInventory();
                return true;
            } else {
                LOGGER.atWarning().log("giveExtraItem: inventory full");
                return false;
            }
        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("giveExtraItem: error");
            return false;
        }
    }

    private boolean boostCraftedItemDurability(@NotNull PlayerRef playerRef, @NotNull String recipeId, double bonusPercent) {
        try {
            com.hypixel.hytale.component.Store<EntityStore> store = getStoreForPlayer(playerRef);
            if (store == null) {
                LOGGER.atWarning().log("boostDurability: could not get entity store");
                return false;
            }

            com.hypixel.hytale.component.Ref<EntityStore> entityRef = playerRef.getReference();
            if (entityRef == null || !entityRef.isValid()) {
                LOGGER.atWarning().log("boostDurability: invalid player entity ref");
                return false;
            }

            Player player = store.getComponent(entityRef, Player.getComponentType());
            if (player == null) {
                LOGGER.atWarning().log("boostDurability: could not get Player component");
                return false;
            }

            Inventory inventory = player.getInventory();
            if (inventory == null) {
                LOGGER.atWarning().log("boostDurability: player has no inventory");
                return false;
            }

            ItemStack recipeOutput = getRecipeOutput(recipeId);
            String targetItemId = recipeOutput != null ? recipeOutput.getItemId() : deriveItemIdFromRecipe(recipeId);

            com.hypixel.hytale.server.core.inventory.container.ItemContainer[] containers = {
                    inventory.getHotbar(), inventory.getStorage()
            };

            for (com.hypixel.hytale.server.core.inventory.container.ItemContainer container : containers) {
                if (container == null) continue;
                for (short slot = 0; slot < container.getCapacity(); slot++) {
                    ItemStack item = container.getItemStack(slot);
                    if (item != null && !item.isEmpty() && targetItemId.equals(item.getItemId())) {
                        double originalMax = item.getMaxDurability();
                        if (originalMax > 0 && !item.isUnbreakable()) {
                            double newMax = originalMax * (1.0 + bonusPercent);
                            ItemStack boosted = item.withMaxDurability(newMax).withDurability(newMax);
                            container.setItemStackForSlot(slot, boosted);
                            player.sendInventory();
                            LOGGER.atInfo().log("boostDurability: boosted '" + targetItemId +
                                    "' slot=" + slot + " maxDur=" + originalMax + " -> " + newMax +
                                    " (+" + (int)(bonusPercent * 100) + "%)");
                            return true;
                        }
                    }
                }
            }

            LOGGER.atInfo().log("boostDurability: no matching item with durability found for '" + targetItemId + "'");
            return false;
        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("boostDurability: error");
            return false;
        }
    }

    private void giveQuestReward(@NotNull PlayerRef playerRef, @NotNull String itemId, int quantity) {
        try {
            com.hypixel.hytale.component.Store<EntityStore> store = getStoreForPlayer(playerRef);
            if (store == null) return;

            com.hypixel.hytale.component.Ref<EntityStore> entityRef = playerRef.getReference();
            if (entityRef == null || !entityRef.isValid()) return;

            Player player = store.getComponent(entityRef, Player.getComponentType());
            if (player == null) return;

            Inventory inventory = player.getInventory();
            if (inventory == null) return;

            ItemStackTransaction tx = inventory.getCombinedHotbarFirst().addItemStack(new ItemStack(itemId, quantity));
            if (tx.succeeded()) {
                player.sendInventory();
            } else {
                LOGGER.atWarning().log("Failed to give quest item " + itemId + " x" + quantity);
            }
        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("Error giving quest reward item");
        }
    }

    private boolean applyPotencyEffect(@NotNull PlayerRef playerRef, float durationSeconds) {
        try {
            com.hypixel.hytale.component.Store<EntityStore> store = getStoreForPlayer(playerRef);
            if (store == null) {
                LOGGER.atWarning().log("Potent Brew: could not get entity store");
                return false;
            }

            com.hypixel.hytale.component.Ref<EntityStore> entityRef = playerRef.getReference();
            if (entityRef == null || !entityRef.isValid()) {
                LOGGER.atWarning().log("Potent Brew: invalid player entity ref");
                return false;
            }

            EffectControllerComponent controller = store.getComponent(entityRef, EffectControllerComponent.getComponentType());
            if (controller == null) {
                LOGGER.atWarning().log("Potent Brew: no EffectControllerComponent on player");
                return false;
            }

            EntityEffect effect = EntityEffect.getAssetMap().getAsset("skills_strength_boost");
            if (effect == null) {
                LOGGER.atWarning().log("Potent Brew: EntityEffect 'skills_strength_boost' not found");
                return false;
            }

            controller.addEffect(entityRef, effect, durationSeconds, OverlapBehavior.OVERWRITE, store);
            LOGGER.atInfo().log("Potent Brew: applied skills_strength_boost for " + durationSeconds + "s");
            return true;
        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("Potent Brew: error applying effect");
            return false;
        }
    }
}
