package io.github.asdru22.fridium.content.props;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * What a prop is drawn as, which may depend on what it names, such as the NPC it is.
 */
public interface PropLook {
    /**
     * What one naming {@code names} ({@link io.github.asdru22.fridium.net.Protocol.EntityState#names}) is drawn as.
     *
     * @throws IllegalArgumentException if it may not name that
     */
    PropPicture of(String names);

    /**
     * All it is ever drawn as.
     */
    List<PropPicture> pictures();

    /**
     * Always {@code picture}.
     */
    static PropLook always(PropPicture picture) {
        return new PropLook() {
            @Override
            public PropPicture of(String names) {
                return picture;
            }

            @Override
            public List<PropPicture> pictures() {
                return List.of(picture);
            }
        };
    }

    /**
     * The {@code picture} of the definition it names: one of {@code all}, found by {@code named}. Both are asked only as
     * something is drawn, so they may be of content not loaded yet.
     */
    static <T> PropLook ofNamed(Supplier<? extends Collection<T>> all, Function<String, T> named,
                                Function<T, PropPicture> picture) {
        return new PropLook() {
            @Override
            public PropPicture of(String names) {
                return picture.apply(named.apply(names));
            }

            @Override
            public List<PropPicture> pictures() {
                return all.get().stream().map(picture).toList();
            }
        };
    }
}
