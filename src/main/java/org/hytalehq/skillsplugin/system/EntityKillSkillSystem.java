package org.hytalehq.skillsplugin.system;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.AnyQuery;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.RefChangeSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.entity.effect.EffectControllerComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.Inventory;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.entities.NPCEntity;
import org.hytalehq.skillsplugin.config.SkillsConfig;
import org.hytalehq.skillsplugin.quest.QuestService;
import org.hytalehq.skillsplugin.skill.SkillType;
import org.hytalehq.skillsplugin.skill.ability.AbilityResult;
import org.hytalehq.skillsplugin.xp.SkillXPService;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;
import java.util.UUID;

public class EntityKillSkillSystem extends RefChangeSystem<EntityStore, DeathComponent> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final double EXECUTION_DURATION_SECONDS = 8.0;

    private static final double EXECUTION_DAMAGE_MULTIPLIER = 20.0;

    private static final double BLOODLUST_DURATION_SECONDS = 10.0;

    private static final double BLOODLUST_DAMAGE_BONUS = 50.0;

    private final SkillXPService xpService;
    private final SkillsConfig config;
    private final QuestService questService;

    public EntityKillSkillSystem(@NotNull SkillXPService xpService, @NotNull SkillsConfig config,
                                  @NotNull QuestService questService) {
        this.xpService = xpService;
        this.config = config;
        this.questService = questService;
    }

    @Override
    @Nonnull
    public ComponentType<EntityStore, DeathComponent> componentType() {
        return DeathComponent.getComponentType();
    }

    @Override
    @Nonnull
    public Query<EntityStore> getQuery() {

        return new AnyQuery<>();
    }

    @Override
    public void onComponentAdded(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull DeathComponent component,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer) {

        LOGGER.atInfo().log("DeathComponent ADDED for entity ref=" + ref);
        processKill(ref, component, store);
    }

    @Override
    public void onComponentSet(
            @Nonnull Ref<EntityStore> ref,
            DeathComponent oldComponent,
            @Nonnull DeathComponent newComponent,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        LOGGER.atInfo().log("DeathComponent SET for entity ref=" + ref);
        processKill(ref, newComponent, store);
    }

    @Override
    public void onComponentRemoved(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull DeathComponent component,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        LOGGER.atInfo().log("DeathComponent REMOVED for entity ref=" + ref);
    }

    private void processKill(@Nonnull Ref<EntityStore> ref,
                             @Nonnull DeathComponent component,
                             @Nonnull Store<EntityStore> store) {
        try {

            PlayerRef deadPlayerRef = store.getComponent(ref, PlayerRef.getComponentType());
            if (deadPlayerRef != null) {
                LOGGER.atInfo().log("Dead entity is a player, skipping");
                return;
            }

            Ref<EntityStore> killerEntityRef = extractKillerRef(component, store);
            if (killerEntityRef == null) {
                LOGGER.atInfo().log("No killer ref found (environmental death or non-player kill)");
                return;
            }

            PlayerRef killerPlayerRef = store.getComponent(killerEntityRef, PlayerRef.getComponentType());
            if (killerPlayerRef == null) {
                LOGGER.atInfo().log("Killer is not a player, skipping");
                return;
            }

            UUID killerUuid = killerPlayerRef.getUuid();

            String entityName = getEntityName(ref, store);
            SkillType skillType = classifyMob(entityName);
            if (skillType == null) return;

            MobTier tier = classifyMobTier(entityName);
            int baseXP = skillType == SkillType.HUNTER ? config.getHunterXP() : config.getSlayerXP();
            int xpAmount = (int) Math.round(baseXP * config.getMultiplierForTier(tier));

            com.hypixel.hytale.server.core.universe.Universe universe =
                    com.hypixel.hytale.server.core.universe.Universe.get();
            if (universe == null) return;

            PlayerRef killerRef = universe.getPlayer(killerUuid);
            SkillXPService.MessageCallback callback = killerRef != null
                    ? message -> killerRef.sendMessage(message)
                    : null;

            xpService.awardXP(killerUuid, skillType, xpAmount, callback);

            questService.recordAction(killerUuid, skillType, callback,
                    (itemId, quantity) -> giveItem(store, killerEntityRef, itemId, quantity));

            if (callback != null) {
                checkAbilities(killerUuid, skillType, callback, xpAmount, store, killerEntityRef);
            }

            LOGGER.atInfo().log("Mob kill: " + killerUuid + " killed " + entityName +
                    " [" + tier.name() + "] -> " + skillType.getDisplayName() + " +" + xpAmount + " XP");

        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("Error processing entity kill for skills");
        }
    }

    @Nullable
    private Ref<EntityStore> extractKillerRef(@Nonnull DeathComponent component,
                                              @Nonnull Store<EntityStore> store) {
        try {
            Damage lastDamage = component.getDeathInfo();
            if (lastDamage == null) return null;

            Damage.Source source = lastDamage.getSource();
            if (!(source instanceof Damage.EntitySource entitySource)) return null;

            Ref<EntityStore> attackerRef = entitySource.getRef();
            if (attackerRef == null || !attackerRef.isValid()) return null;

            PlayerRef attackerPlayerRef = store.getComponent(attackerRef, PlayerRef.getComponentType());
            if (attackerPlayerRef == null) return null;

            return attackerRef;
        } catch (Exception e) {
            LOGGER.atFine().log("Could not extract killer ref from death component");
            return null;
        }
    }

    private String getEntityName(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        try {
            NPCEntity npc = store.getComponent(ref, NPCEntity.getComponentType());
            if (npc != null) {
                String roleName = npc.getRoleName();
                if (roleName != null && !roleName.isEmpty()) {
                    return roleName.toLowerCase();
                }
            }
            return "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }

    private SkillType classifyMob(@NotNull String entityName) {
        String name = entityName.toLowerCase();

        if (name.contains("zombie") || name.contains("skeleton") || name.contains("spider") ||
                name.contains("creeper") || name.contains("trork") || name.contains("kweebec_hostile") ||
                name.contains("void") || name.contains("scarak") || name.contains("raptor") ||
                name.contains("hostile") || name.contains("undead") || name.contains("demon") ||
                name.contains("wraith") || name.contains("golem_hostile") || name.contains("slime")) {
            return SkillType.SLAYER;
        }

        if (name.contains("chicken") || name.contains("cow") || name.contains("pig") ||
                name.contains("sheep") || name.contains("rabbit") || name.contains("deer") ||
                name.contains("fox") || name.contains("kweebec") || name.contains("feran") ||
                name.contains("passive") || name.contains("friendly") || name.contains("animal") ||
                name.contains("fish") || name.contains("bird") || name.contains("tetrabird") ||
                name.contains("frog") || name.contains("squirrel") || name.contains("cat") ||
                name.contains("dog") || name.contains("horse") || name.contains("donkey") ||
                name.contains("goat") || name.contains("ram") || name.contains("boar")) {
            return SkillType.HUNTER;
        }

        return SkillType.HUNTER;
    }

    private MobTier classifyMobTier(@NotNull String entityName) {
        String name = entityName.toLowerCase();

        if (name.contains("boss") || name.contains("king") || name.contains("queen") ||
                name.contains("lord") || name.contains("overlord") || name.contains("ancient") ||
                name.contains("legendary") || name.contains("titan")) {
            return MobTier.BOSS;
        }

        if (name.contains("elite") || name.contains("praetorian") || name.contains("champion") ||
                name.contains("captain") || name.contains("commander") || name.contains("armored") ||
                name.contains("guardian") || name.contains("sentinel") || name.contains("warden")) {
            return MobTier.ELITE;
        }

        if (name.contains("archer") || name.contains("warrior") || name.contains("brute") ||
                name.contains("mage") || name.contains("scout") || name.contains("ranger") ||
                name.contains("shaman") || name.contains("berserker") || name.contains("knight") ||
                name.contains("sorcerer") || name.contains("assassin")) {
            return MobTier.STRONG;
        }

        return MobTier.BASIC;
    }

    private void checkAbilities(@NotNull UUID uuid, @NotNull SkillType skillType,
                                @NotNull SkillXPService.MessageCallback callback,
                                int baseXpAwarded,
                                @NotNull Store<EntityStore> store,
                                @NotNull Ref<EntityStore> killerEntityRef) {
        switch (skillType) {
            case HUNTER -> {
                AbilityResult gathering = xpService.checkAbility(uuid, "hunters_gathering");
                if (gathering.triggered()) {
                    callback.sendMessage(
                            com.hypixel.hytale.server.core.Message.join(
                                    com.hypixel.hytale.server.core.Message.raw("Hunter's Gathering! ").color(new java.awt.Color(85, 255, 85)),
                                    com.hypixel.hytale.server.core.Message.raw("+" + baseXpAwarded + " bonus Hunter XP").color(new java.awt.Color(255, 255, 85))
                            )
                    );
                    xpService.awardXP(uuid, SkillType.HUNTER, baseXpAwarded, null);
                }
                AbilityResult strength = xpService.checkAbility(uuid, "hunters_strength");
                if (strength.triggered()) {
                    double duration = xpService.getAbilityValue(uuid, "hunters_strength");
                    callback.sendMessage(
                            com.hypixel.hytale.server.core.Message.join(
                                    com.hypixel.hytale.server.core.Message.raw("Hunter's Strength! ").color(new java.awt.Color(255, 85, 85)),
                                    com.hypixel.hytale.server.core.Message.raw("Damage boost for " + (int) duration + "s").color(new java.awt.Color(255, 165, 0))
                            )
                    );
                    applyEffect(store, killerEntityRef, "skills_strength_boost", (float) duration);
                }
            }
            case SLAYER -> {

                AbilityResult execution = xpService.checkAbility(uuid, "execution");
                if (execution.triggered()) {
                    double bonusPercent = xpService.getAbilityValue(uuid, "execution") * EXECUTION_DAMAGE_MULTIPLIER;
                    double duration = EXECUTION_DURATION_SECONDS;
                    SkillsDamageBoostSystem.grantBuff(uuid, bonusPercent, duration);
                    callback.sendMessage(
                            com.hypixel.hytale.server.core.Message.join(
                                    com.hypixel.hytale.server.core.Message.raw("Execution! ").color(new java.awt.Color(255, 85, 85)),
                                    com.hypixel.hytale.server.core.Message.raw("+" + (int) bonusPercent + "% bonus damage for " + (int) duration + "s").color(new java.awt.Color(255, 165, 0))
                            )
                    );
                }

                AbilityResult bloodlust = xpService.checkAbility(uuid, "bloodlust");
                if (bloodlust.triggered()) {
                    SkillsDamageBoostSystem.grantBuff(uuid, BLOODLUST_DAMAGE_BONUS, BLOODLUST_DURATION_SECONDS);
                    callback.sendMessage(
                            com.hypixel.hytale.server.core.Message.join(
                                    com.hypixel.hytale.server.core.Message.raw("Bloodlust! ").color(new java.awt.Color(170, 0, 0)).bold(true),
                                    com.hypixel.hytale.server.core.Message.raw("+" + (int) BLOODLUST_DAMAGE_BONUS + "% bonus damage for " + (int) BLOODLUST_DURATION_SECONDS + "s").color(new java.awt.Color(255, 85, 85))
                            )
                    );
                }
            }
            default -> {}
        }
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
                LOGGER.atWarning().log("Failed to give quest item " + itemId + " x" + quantity);
            }
        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("Error giving quest item to player");
        }
    }

    private void applyEffect(@NotNull Store<EntityStore> store,
                             @NotNull Ref<EntityStore> entityRef,
                             @NotNull String effectId,
                             float durationSeconds) {
        try {
            EffectControllerComponent controller = store.getComponent(
                    entityRef, EffectControllerComponent.getComponentType());
            if (controller == null) {
                LOGGER.atFine().log("No EffectControllerComponent on entity, skipping effect");
                return;
            }

            EntityEffect effect = EntityEffect.getAssetMap().getAsset(effectId);
            if (effect == null) {
                LOGGER.atWarning().log("EntityEffect '" + effectId + "' not found in asset map");
                return;
            }

            controller.addEffect(entityRef, effect, durationSeconds, OverlapBehavior.OVERWRITE, store);
        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("Error applying effect '" + effectId + "'");
        }
    }
}
