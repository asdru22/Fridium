package io.github.asdru22.fridium.lwjgl3;

import com.badlogic.gdx.Files.FileType;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.badlogic.gdx.scenes.scene2d.utils.UIUtils;
import org.lwjgl.glfw.GLFW;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.GameWindow;
import io.github.asdru22.fridium.client.PreferencesSettingsStore;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.launch.LaunchOptions;

/** Launches the desktop (LWJGL3) application. */
public class Lwjgl3Launcher {
    /** Where libGDX keeps preferences, in the user's home folder. */
    private static final String PREFERENCES = ".prefs/";

    public static void main(String[] args) {
        if (StartupHelper.startNewJvmIfRequired()) return; // This handles macOS support and helps on Windows.

        if (UIUtils.isLinux){
            // Prefer X11 when on Linux and there is a display.
            // Doing this may be required to Snap-package this application or to publish via Steam.
            // It may require XWayland, a compatibility layer, on machines using Wayland.
            // LWJGL 3.3.3 and earlier always use X11 compatibility, and don't need this hint.
            String display = System.getenv("DISPLAY");
            if (display != null && !display.isEmpty()) GLFW.glfwInitHint(GLFW.GLFW_PLATFORM, GLFW.GLFW_PLATFORM_X11);
        }

        // Creates a new Lwjgl3Application that runs your main class with the specified configuration.
        createApplication();
    }

    private static Lwjgl3Application createApplication() {
        return new Lwjgl3Application(new Main(), getDefaultConfiguration());
    }

    private static Lwjgl3ApplicationConfiguration getDefaultConfiguration() {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Fridium");
        //// Vsync limits the frames per second to what your hardware can display, and helps eliminate
        //// screen tearing. This setting doesn't always work on Linux, so the line after is a safeguard.
        configuration.useVsync(true);
        //// Limits FPS to the refresh rate of the currently active monitor, plus 1 to try to match fractional
        //// refresh rates. The Vsync setting above should limit the actual FPS to match the monitor.
        configuration.setForegroundFPS(Lwjgl3ApplicationConfiguration.getDisplayMode().refreshRate + 1);
        //// If you remove the above line and set Vsync to false, you can get unlimited FPS, which can be
        //// useful for testing performance, but can also be very stressful to some hardware.
        //// You may also need to configure GPU drivers to fully disable Vsync; this can cause screen tearing.

        configuration.setPreferencesConfig(PREFERENCES, FileType.External);
        if (GameWindow.opensFullscreen(settings(), LaunchOptions.fromSystemProperties().fullscreen()))
            configuration.setFullscreenMode(Lwjgl3ApplicationConfiguration.getDisplayMode());
        else configuration.setWindowedMode(GameWindow.WIDTH, GameWindow.HEIGHT);
        // Twice the sounds at once as usual, for a full party's fights; the buffers are libGDX's own.
        configuration.setAudioConfig(32, 512, 9);
        // Tells Main, which goes silent; the game goes on.
        configuration.setPauseWhenLostFocus(true);
        // Game icon, in lwjgl3/src/main/resources/ .
        configuration.setWindowIcon("icon.png");

        //// This could improve compatibility with Windows machines with buggy OpenGL drivers, Macs
        //// with Apple Silicon that have to emulate compatibility with OpenGL anyway, and more.
        //// This uses the dependency `com.badlogicgames.gdx:gdx-lwjgl3-angle` to function.
        //// You would need to add this line to lwjgl3/build.gradle , below the dependency on `gdx-backend-lwjgl3`:
        ////     implementation "com.badlogicgames.gdx:gdx-lwjgl3-angle:$gdxVersion"
        //// You can choose to add the following line and the mentioned dependency if you want; they
        //// are not intended for games that use GL30 (which is compatibility with OpenGL ES 3.0).
        //// Know that it might not work well in some cases.
//        configuration.setOpenGLEmulation(Lwjgl3ApplicationConfiguration.GLEmulation.ANGLE_GLES20, 0, 0);

        return configuration;
    }

    /** The player's settings, read before there is an application to ask for them: the window opens as they say. */
    private static Settings settings() {
        return new PreferencesSettingsStore(new Lwjgl3Preferences(PreferencesSettingsStore.FILE, PREFERENCES)).load();
    }
}