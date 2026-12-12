package io.github.asdru22.fridium.ecs;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class World {
	private final List<Entity> entities = new ArrayList<>();
	private final List<GameSystem> systems = new ArrayList<>();
	private final List<Entity> despawned = new ArrayList<>();
	private float freeze;

	public Entity spawn() {
		var e = new Entity();
		entities.add(e);
		return e;
	}

	/** Removes the entity after the current system finishes, so systems can despawn while iterating. */
	public void despawn(Entity e) {
		despawned.add(e);
	}

	public World addSystem(GameSystem system) {
		systems.add(system);
		return this;
	}

	/**
	 * Hitstop: for the next {@code seconds}, systems still run (so the frame is drawn) but with a delta of 0, freezing
	 * the game. A longer freeze already running is kept; freezes do not stack.
	 */
	public void freeze(float seconds) {
		freeze = Math.max(freeze, seconds);
	}

	public void update(float delta) {
		if (freeze > 0) {
			freeze -= delta;
			delta = 0;
		}
		for (var s : systems) {
			s.update(this, delta);
			if (!despawned.isEmpty()) {
				entities.removeAll(despawned);
				despawned.clear();
			}
		}
	}

	public <A extends Component> void each(Class<A> a, Consumer<A> f) {
		for (var e : entities) e.getComponent(a).ifPresent(f);
	}

	public <A extends Component, B extends Component> void each(
			Class<A> a, Class<B> b, BiConsumer<A, B> f) {
		for (var e : entities) e.getComponent(a).ifPresent(x -> e.getComponent(b).ifPresent(y -> f.accept(x, y)));
	}

	public <A extends Component, B extends Component, C extends Component> void each(
			Class<A> a, Class<B> b, Class<C> c, TriConsumer<A, B, C> f) {
		for (var e : entities)
			e.getComponent(a).ifPresent(x -> e.getComponent(b).ifPresent(y -> e.getComponent(c).ifPresent(z -> f.accept(x, y, z))));
	}

	/** Like {@link #each(Class, Consumer)}, but also passes the entity. */
	public <A extends Component> void eachEntity(Class<A> a, BiConsumer<Entity, A> f) {
		for (var e : entities) e.getComponent(a).ifPresent(x -> f.accept(e, x));
	}

	/** Like {@link #each(Class, Class, BiConsumer)}, but also passes the entity, to look up optional components. */
	public <A extends Component, B extends Component> void eachEntity(
			Class<A> a, Class<B> b, TriConsumer<Entity, A, B> f) {
		for (var e : entities)
			e.getComponent(a).ifPresent(x -> e.getComponent(b).ifPresent(y -> f.accept(e, x, y)));
	}

	@FunctionalInterface
	public interface TriConsumer<A, B, C> {
		void accept(A a, B b, C c);
	}
}
