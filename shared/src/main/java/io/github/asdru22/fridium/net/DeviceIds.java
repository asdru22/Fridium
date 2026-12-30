package io.github.asdru22.fridium.net;

import java.util.regex.Pattern;

/**
 * What the id of a player's computer ({@link Protocol.Join#device}) looks like: a UUID as text. It names the player's hero
 * in the save, so the server takes nothing else from a client, such as text no file can hold.
 */
public final class DeviceIds {
    private static final Pattern UUID = Pattern.compile("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}");

    private DeviceIds() {
    }

    /**
     * {@code device} if it is such an id, else null.
     */
    public static String checked(String device) {
        return device != null && UUID.matcher(device).matches() ? device : null;
    }
}
