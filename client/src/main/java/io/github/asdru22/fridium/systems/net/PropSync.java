package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.WorldSound;
import io.github.asdru22.fridium.net.Protocol;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * Client side: keeps a replica of each prop the server told of ({@link Protocol.PropState}), which no snapshot has. As
 * all else but the own hero is drawn some ticks behind ({@link SnapshotTimeline}), what happens to a prop is shown when
 * the tick it happened on is drawn, as {@link LevelSync} does with tiles: a chest is not gone before the hero is seen
 * opening it. Each sounds as it comes and goes, as its {@link PropDef} says, but for those that stood there before the
 * client came.
 */
final class PropSync {
    /**
     * Spawns the replica of a prop, for this to give all that may change of it.
     */
    private final BiFunction<World, Protocol.PropState, Entity> spawner;
    /**
     * Those drawn now, by network id.
     */
    private final IntMap<Standing> props = new IntMap<>();
    /**
     * What is not drawn yet, oldest first.
     */
    private final Array<Pending> pending = new Array<>();

    PropSync(BiFunction<World, Protocol.PropState, Entity> spawner) {
        this.spawner = spawner;
    }

    /**
     * A prop came, or something about it changed. Spawns an entity: call outside iteration.
     */
    void received(World world, Protocol.PropState message) {
        // Not when its tick is drawn: the first snapshot is drawn as soon as it is here, and the level shows at once.
        if (message.standing) stand(world, message);
        else pending.add(new Pending(message.tick, w -> stand(w, message)));
    }

    /**
     * A prop is gone.
     */
    void received(World world, Protocol.PropGone message) {
        pending.add(new Pending(message.tick, w -> remove(w, message.id)));
    }

    /**
     * Shows what happened up to server tick {@code tick}, the one being drawn. Call outside iteration.
     */
    void show(World world, float tick) {
        while (!pending.isEmpty() && pending.first().tick <= tick) pending.removeIndex(0).shown.accept(world);
    }

    private void stand(World world, Protocol.PropState s) {
        var known = props.get(s.id);
        if (known != null) {
            update(known.replica, s);
            return;
        }
        var prop = new Standing(Props.get(s.prop), spawner.apply(world, s));
        props.put(s.id, prop);
        update(prop.replica, s);
        if (!s.standing) WorldSound.playAt(world, prop.def.arrival(), prop.replica);
    }

    /**
     * Gives {@code prop} all that may change while it stands.
     */
    private static void update(Entity prop, Protocol.PropState s) {
        prop.getComponent(TransformComponent.class).ifPresent(t -> t.pos.set(s.f, s.g, s.h));
        prop.getComponent(FacingComponent.class).ifPresent(f -> f.direction = FacingComponent.Direction.of(s.facing));
        prop.getComponent(DoorStateComponent.class).ifPresent(door -> {
            door.waiting = List.of(s.waiting);
            door.shut = s.shut;
        });
        if (s.radius <= 0) {
            prop.removeComponent(AreaIndicatorComponent.class);
            return;
        }
        var circle = prop.getOrAdd(AreaIndicatorComponent.class, AreaIndicatorComponent::new);
        circle.area.radius = s.radius;
        circle.area.pulse = s.areaPulse;
        circle.outline.set(s.areaOutline);
        circle.fill.set(s.areaFill);
    }

    private void remove(World world, int id) {
        var prop = props.remove(id);
        if (prop == null) return;
        WorldSound.playAt(world, prop.def.departure(), prop.replica);
        world.despawn(prop.replica);
    }

    private record Standing(PropDef def, Entity replica) {
    }

    /**
     * What is shown once {@code tick} is drawn.
     */
    private record Pending(int tick, Consumer<World> shown) {
    }
}
