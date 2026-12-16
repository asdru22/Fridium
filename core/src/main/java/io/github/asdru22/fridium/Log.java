package io.github.asdru22.fridium;

import com.badlogic.gdx.Gdx;

/**
 * Logging through libGDX's application, which tests run without: there it says nothing. Server code may log from the
 * tick thread; logging is not GL.
 */
public final class Log {
    private Log() {
    }

    public static void info(String tag, String message) {
        if (Gdx.app != null) Gdx.app.log(tag, message);
    }

    public static void error(String tag, String message, Throwable cause) {
        if (Gdx.app != null) Gdx.app.error(tag, message, cause);
    }
}
