package io.github.asdru22.fridium.ecs;

import java.util.Optional;
import java.util.function.BiFunction;

public final class Entity {
	private final ComponentMap components = new ComponentMap();

	public <T extends Component> Entity addComponent(Class<T> type, T component) {
		components.put(type, component);
		return this;
	}

	public <T extends Component> Optional<T> getComponent(Class<T> type) {
		return components.find(type);
	}

	public boolean hasComponent(Class<? extends Component> type) {
		return components.has(type);
	}

	public <A extends Component, B extends Component, R> Optional<R> with(
			Class<A> a, Class<B> b, BiFunction<A, B, Optional<R>> f) {
		return getComponent(a).flatMap(x -> getComponent(b).flatMap(y -> f.apply(x, y)));
	}
}
