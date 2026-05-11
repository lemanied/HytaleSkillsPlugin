package org.hytalehq.skillsplugin.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.event.events.ecs.PlaceBlockEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.math.vector.Vector3i;

import javax.annotation.Nonnull;

public class BlockPlaceSkillSystem extends EntityEventSystem<EntityStore, PlaceBlockEvent> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final PlacedBlockTracker blockTracker;

    public BlockPlaceSkillSystem(@Nonnull PlacedBlockTracker blockTracker) {
        super(PlaceBlockEvent.class);
        this.blockTracker = blockTracker;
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
                       @Nonnull PlaceBlockEvent event) {

        if (event.isCancelled()) return;

        try {
            Ref<EntityStore> entityRef = chunk.getReferenceTo(index);
            if (entityRef == null || !entityRef.isValid()) return;

            PlayerRef playerRef = store.getComponent(entityRef, PlayerRef.getComponentType());
            if (playerRef == null) return;

            Vector3i pos = event.getTargetBlock();
            blockTracker.trackPlacement(pos.x, pos.y, pos.z);

        } catch (Exception e) {
            LOGGER.atWarning().withCause(e).log("Error processing block place event for skills");
        }
    }
}
