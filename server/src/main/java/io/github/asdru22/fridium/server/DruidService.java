package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Server side: {@link NpcWindow#RESET}, the Druids of one {@link Match}. A Druid resets the skill tree of any hero, for
 * free and as often as its player likes ({@link HeroSheet#resetSkills}).
 */
final class DruidService implements NpcService {
    private final World world;
    private final LevelRecorder recorder;
    private final Customers customers;

    DruidService(World world, LevelRecorder recorder, Customers customers) {
        this.world = world;
        this.recorder = recorder;
        this.customers = customers;
    }

    @Override
    public void listen(MessageHandlers<Integer> handlers) {
        handlers.on(Protocol.ResetSkills.class, this::reset);
    }

    /**
     * Its window shows only the skills, which the client has.
     */
    @Override
    public void opened(int connection, Entity npc) {
    }

    /**
     * Resets the skills of the player of {@code connection}, whose living hero must have that Druid's window open and
     * still be near it. A second click finds no skill left and does nothing.
     */
    private void reset(int connection, Protocol.ResetSkills asked) {
        customers.living(connection).filter(player -> Npc.visited(player.hero, NpcWindow.RESET, asked.npc).isPresent())
            .ifPresent(player -> {
                var changed = player.sheet.resetSkills(world, player.hero);
                if (changed.isEmpty()) return;
                recorder.skillsReset();
                Log.info("Server", player.name + " reset its skills");
                customers.changed(connection, player, changed);
            });
    }
}
