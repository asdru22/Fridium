package io.github.asdru22.fridium.ecs;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Holds the entities and runs the systems. Queries visit entities in spawn order and look components up directly, so
 * a query costs one map lookup per entity and class, without allocating.
 */
public final class World {
    private final List<Entity> entities = new ArrayList<>();
    private final List<GameSystem> systems = new ArrayList<>();
    /**
     * Entities to remove after the current system; by identity, so removing them is one pass over the list.
     */
    private final Set<Entity> despawned = Collections.newSetFromMap(new IdentityHashMap<>());

    public Entity spawn() {
        var e = new Entity();
        entities.add(e);
        return e;
    }

    /**
     * Removes the entity after the current system finishes, so systems can despawn while iterating.
     */
    public void despawn(Entity e) {
        despawned.add(e);
    }

    /**
     * Removes every entity despawned since the last system ran, for despawns made outside {@link #update}: otherwise
     * they wait for the next update, which a world left idle may not get for a while.
     */
    public void removeDespawned() {
        if (despawned.isEmpty()) return;
        entities.removeIf(despawned::contains);
        despawned.clear();
    }

    /**
     * Whether the entity is in the world: spawned, and not yet removed after a {@link #despawn}.
     */
    public boolean contains(Entity e) {
        return entities.contains(e);
    }

    public World addSystem(GameSystem system) {
        systems.add(system);
        return this;
    }

    public void update(float delta) {
        for (var s : systems) {
            s.update(this, delta);
            if (!despawned.isEmpty()) {
                entities.removeIf(despawned::contains);
                despawned.clear();
            }
        }
    }

    public <A extends Component> void each(Class<A> a, Consumer<A> f) {
        for (var e : entities) {
            var x = e.get(a);
            if (x != null) f.accept(x);
        }
    }

    public <A extends Component, B extends Component> void each(
        Class<A> a, Class<B> b, BiConsumer<A, B> f) {
        for (var e : entities) {
            var x = e.get(a);
            if (x == null) continue;
            var y = e.get(b);
            if (y != null) f.accept(x, y);
        }
    }

    public <A extends Component, B extends Component, C extends Component> void each(
        Class<A> a, Class<B> b, Class<C> c, TriConsumer<A, B, C> f) {
        for (var e : entities) {
            var x = e.get(a);
            if (x == null) continue;
            var y = e.get(b);
            if (y == null) continue;
            var z = e.get(c);
            if (z != null) f.accept(x, y, z);
        }
    }

    /**
     * Like {@link #each(Class, Consumer)}, but also passes the entity.
     */
    public <A extends Component> void eachEntity(Class<A> a, BiConsumer<Entity, A> f) {
        for (var e : entities) {
            var x = e.get(a);
            if (x != null) f.accept(e, x);
        }
    }

    /**
     * Like {@link #each(Class, Class, BiConsumer)}, but also passes the entity, to look up optional components.
     */
    public <A extends Component, B extends Component> void eachEntity(
        Class<A> a, Class<B> b, TriConsumer<Entity, A, B> f) {
        for (var e : entities) {
            var x = e.get(a);
            if (x == null) continue;
            var y = e.get(b);
            if (y != null) f.accept(e, x, y);
        }
    }

    /**
     * The first entity with the component, in spawn order.
     */
    public Optional<Entity> first(Class<? extends Component> a) {
        for (var e : entities) if (e.get(a) != null) return Optional.of(e);
        return Optional.empty();
    }

    /**
     * Component {@code b} of {@link #first the first entity} with component {@code a}, if that entity has one; such as
     * a part of the own hero on the client.
     */
    public <B extends Component> Optional<B> firstWith(Class<? extends Component> a, Class<B> b) {
        return first(a).flatMap(e -> e.getComponent(b));
    }

    /**
     * The first entity with both components that {@code test} accepts, in spawn order.
     */
    public <A extends Component, B extends Component> Optional<Entity> find(
        Class<A> a, Class<B> b, TriPredicate<Entity, A, B> test) {
        for (var e : entities) {
            var x = e.get(a);
            if (x == null) continue;
            var y = e.get(b);
            if (y != null && test.test(e, x, y)) return Optional.of(e);
        }
        return Optional.empty();
    }

    @FunctionalInterface
    public interface TriPredicate<A, B, C> {
        boolean test(A a, B b, C c);
    }

    @FunctionalInterface
    public interface TriConsumer<A, B, C> {
        void accept(A a, B b, C c);
    }
}
