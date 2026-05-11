package org.hytalehq.skillsplugin.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.AnyQuery;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SkillsDamageBoostSystem extends DamageEventSystem {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final ConcurrentHashMap<UUID, ExecutionBuff> ACTIVE_BUFFS = new ConcurrentHashMap<>();

    public static void grantBuff(@NotNull UUID uuid, double bonusPercent, double durationSeconds) {
        long expiresAt = System.currentTimeMillis() + (long) (durationSeconds * 1000);
        ACTIVE_BUFFS.put(uuid, new ExecutionBuff(bonusPercent, expiresAt));
        LOGGER.atInfo().log("Execution buff granted: " + uuid + " +" + bonusPercent + "% for " + durationSeconds + "s");
    }

    public static boolean hasBuff(@NotNull UUID uuid) {
        ExecutionBuff buff = ACTIVE_BUFFS.get(uuid);
        if (buff == null) return false;
        if (System.currentTimeMillis() > buff.expiresAt) {
            ACTIVE_BUFFS.remove(uuid);
            return false;
        }
        return true;
    }

    public static void clearBuffs(@NotNull UUID uuid) {
        ACTIVE_BUFFS.remove(uuid);
    }

    @Override
    @Nullable
    public SystemGroup<EntityStore> getGroup() {

        return DamageModule.get().getFilterDamageGroup();
    }

    @Override
    @Nonnull
    public Query<EntityStore> getQuery() {
        return new AnyQuery<>();
    }

    @Override
    public void handle(
            int index,
            @Nonnull ArchetypeChunk<EntityStore> archetypeChunk,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer,
            @Nonnull Damage damage
    ) {
        if (damage.isCancelled()) return;

        Damage.Source source = damage.getSource();
        if (!(source instanceof Damage.EntitySource entitySource)) return;

        Ref<EntityStore> attackerRef = entitySource.getRef();
        if (attackerRef == null || !attackerRef.isValid()) return;

        PlayerRef attackerPlayerRef = store.getComponent(attackerRef, PlayerRef.getComponentType());
        if (attackerPlayerRef == null) return;

        UUID attackerUuid = attackerPlayerRef.getUuid();
        ExecutionBuff buff = ACTIVE_BUFFS.get(attackerUuid);
        if (buff == null) return;

        if (System.currentTimeMillis() > buff.expiresAt) {
            ACTIVE_BUFFS.remove(attackerUuid);
            return;
        }

        float original = damage.getAmount();
        float multiplier = 1.0f + (float) (buff.bonusPercent / 100.0);
        float boosted = original * multiplier;
        damage.setAmount(boosted);

        LOGGER.atFine().log("Execution boost: " + attackerUuid +
                " damage " + original + " -> " + boosted +
                " (+" + buff.bonusPercent + "%)");
    }

    private record ExecutionBuff(double bonusPercent, long expiresAt) {}
}
