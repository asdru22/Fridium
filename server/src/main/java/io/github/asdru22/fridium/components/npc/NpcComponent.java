package io.github.asdru22.fridium.components.npc;

import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.ecs.Component;

import java.util.Set;

/**
 * Server side: who an NPC is, and so what a click on it opens.
 */
public final class NpcComponent implements Component {
    public final NpcDef def;
    /**
     * The mob markers whose mobs keep it away while they live: those of the level's bosses
     * ({@link io.github.asdru22.fridium.level.BossMarkers}), as for a chest
     * ({@link io.github.asdru22.fridium.components.inventory.ChestComponent#keepers}); empty where there is none.
     */
    public final Set<Marker> keepers;
    /**
     * Whether a mob of {@link #keepers} lives, as {@link io.github.asdru22.fridium.systems.level.DoorLockSystem} saw it
     * this tick: nobody sees or clicks it then. Shut until that system looked.
     */
    public boolean shut;

    public NpcComponent(NpcDef def, Set<Marker> keepers) {
        this.def = def;
        this.keepers = Set.copyOf(keepers);
        shut = !keepers.isEmpty();
    }
}
