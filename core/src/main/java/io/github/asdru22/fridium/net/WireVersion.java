package io.github.asdru22.fridium.net;

import com.esotericsoftware.kryo.Kryo;
import io.github.asdru22.fridium.content.ContentFingerprint;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * A number that changes whenever the messages do: two copies of the game understand each other only if theirs are the
 * same. Kryo writes classes and enum constants as their index and fields by position, so copies that differ would read
 * each other's messages wrong without noticing. Worked out from what {@link Network#register} registers, so nobody has
 * to remember to raise it. The content both know counts too ({@link ContentFingerprint}), as messages name it by id.
 */
public final class WireVersion {
    public static final int CURRENT = current();
    private static final String OWN = "io.github.asdru22.fridium.";

    private WireVersion() {
    }

    private static int current() {
        var kryo = new Kryo();
        Network.register(kryo);
        return 31 * of(kryo) + ContentFingerprint.current();
    }

    /**
     * The version of the classes registered with {@code kryo}, in their order.
     */
    static int of(Kryo kryo) {
        var shape = new StringBuilder();
        for (int id = 0; id < kryo.getNextRegistrationId(); id++) {
            var registration = kryo.getRegistration(id);
            if (registration != null) shape.append(id).append(' ').append(shape(registration.getType())).append('\n');
        }
        return shape.toString().hashCode();
    }

    /**
     * {@code type}'s name with what Kryo writes of it. Classes of the JDK go by name only: their fields may differ
     * between Java versions, and Kryo does not write them.
     */
    private static String shape(Class<?> type) {
        if (!type.getName().startsWith(OWN)) return type.getName();
        if (type.isEnum()) return Arrays.stream(type.getEnumConstants())
            .map(constant -> ((Enum<?>) constant).name())
            .collect(Collectors.joining(",", type.getName() + "(", ")"));
        return Arrays.stream(type.getDeclaredFields())
            .filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic())
            .map(WireVersion::shape)
            .sorted()
            .collect(Collectors.joining(",", type.getName() + "(", ")"));
    }

    private static String shape(Field field) {
        return field.getName() + ":" + field.getType().getName();
    }
}
