package io.github.asdru22.fridium.systems.npc;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.components.npc.VisitComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.physics.Reach;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Queue;

/**
 * Server side: which NPC's window each hero has open ({@link VisitComponent}). A living hero opens it when its player
 * clicks the NPC (a {@link io.github.asdru22.fridium.net.Protocol.Interact} that {@link #request} queues) within
 * {@link PropDef#reach}, unless it is still {@link NpcComponent#shut}; it closes once the hero dies or is farther than
 * {@link Npc#KEEP}, or its player closes it ({@link #leave}). The {@link Listener} hears only of changes, so a second click on the same NPC says nothing. Add it
 * after physics, after {@link io.github.asdru22.fridium.systems.combat.DeathSystem}, so a death closes it in the same
 * tick, and after {@link io.github.asdru22.fridium.systems.level.DoorLockSystem}.
 */
public final class VisitSystem implements GameSystem {
    private final Listener listener;
    /**
     * Clicks not handled yet. Filled and drained on the tick thread.
     */
    private final Queue<Request> requests = new ArrayDeque<>();

    public VisitSystem(Listener listener) {
        this.listener = listener;
    }

    /**
     * Queues {@code hero}'s click on the NPC with network id {@code npcId}, for the next update.
     */
    public void request(Entity hero, int npcId) {
        requests.add(new Request(hero, npcId));
    }

    /**
     * {@code hero}'s player closed the window, at once and without telling the {@link Listener}. Clicks sent before that
     * are forgotten, as the window they would open is the one just closed.
     */
    public void leave(Entity hero) {
        requests.removeIf(request -> request.hero() == hero);
        hero.removeComponent(VisitComponent.class);
    }

    @Override
    public void update(World world, float delta) {
        var gone = new ArrayList<Entity>();
        world.eachEntity(VisitComponent.class, (hero, visit) -> {
            if (!world.contains(visit.npc()) || !Npc.keeps(hero, visit.npc())) gone.add(hero);
        });
        for (var hero : gone) {
            hero.removeComponent(VisitComponent.class);
            listener.closed(hero);
        }
        for (Request r; (r = requests.poll()) != null; ) handle(world, r);
    }

    private void handle(World world, Request request) {
        var hero = request.hero();
        if (!world.contains(hero) || hero.hasComponent(DyingComponent.class)) return;
        var npc = world.find(NpcComponent.class, NetIdComponent.class, (e, n, id) -> id.id() == request.npcId() && !n.shut)
            .orElse(null);
        if (npc == null || hero.getComponent(VisitComponent.class).filter(v -> v.npc() == npc).isPresent()) return;
        var from = hero.getComponent(TransformComponent.class);
        var at = npc.getComponent(TransformComponent.class);
        if (from.isEmpty() || at.isEmpty() || !Reach.within(from.get().pos, at.get().pos, Props.NPC.reach())) return;
        hero.addComponent(VisitComponent.class, new VisitComponent(npc));
        listener.opened(hero, npc);
    }

    private record Request(Entity hero, int npcId) {
    }

    /**
     * Told of every window that opens, and of every one that closes other than by its player's wish.
     */
    public interface Listener {
        void opened(Entity hero, Entity npc);

        void closed(Entity hero);
    }
}
