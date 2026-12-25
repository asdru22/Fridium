package io.github.asdru22.fridium.net.rtc;

import dev.onvoid.webrtc.PeerConnectionFactory;
import dev.onvoid.webrtc.PeerConnectionObserver;
import dev.onvoid.webrtc.RTCConfiguration;
import dev.onvoid.webrtc.RTCPeerConnection;
import dev.onvoid.webrtc.media.audio.HeadlessAudioDeviceModule;
import io.github.asdru22.fridium.Log;

import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * The WebRTC library, and the one thread everything about connections happens on: events from the library and from the
 * matchmaker are only handed over to it, so connections need no locks and the library's own threads never wait. Nothing
 * on it may block, as every player's messages pass through it. Must be {@link #close}d: the library's threads would keep
 * the game running after its window closed.
 */
final class RtcEngine {
    /**
     * Seconds {@link #close} waits for everything to end.
     */
    private static final int PATIENCE = 3;

    private final ScheduledThreadPoolExecutor thread = new ScheduledThreadPoolExecutor(1, task -> {
        var thread = new Thread(task, "Fridium WebRTC");
        thread.setDaemon(true);
        return thread;
    });
    /**
     * Null until first needed: loading the library takes about a second the first time.
     */
    private PeerConnectionFactory factory;
    private HeadlessAudioDeviceModule audio;

    RtcEngine() {
        thread.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
    }

    /**
     * Runs {@code task} on the thread, after those given before; never once {@link #close}d.
     */
    void run(Runnable task) {
        after(0, task);
    }

    /**
     * Runs {@code task} on the thread in {@code millis} milliseconds, unless {@link #close}d by then.
     */
    void after(long millis, Runnable task) {
        try {
            thread.schedule(() -> guarded(task), millis, TimeUnit.MILLISECONDS);
        } catch (RejectedExecutionException e) {
            // Closed: whatever this was about is over.
        }
    }

    private static void guarded(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException | LinkageError e) {
            Log.error("WebRTC", "Failed", e);
        }
    }

    /**
     * Loads the library, if it was not yet. On the thread only.
     */
    void load() {
        if (factory != null) return;
        // The library is made for calls: without this it would open the sound card.
        audio = new HeadlessAudioDeviceModule();
        factory = PeerConnectionFactory.builder().setAudioDeviceModule(audio).build();
    }

    /**
     * A new connection, not made yet. On the thread only.
     */
    RTCPeerConnection connection(RTCConfiguration configuration, PeerConnectionObserver observer) {
        load();
        return factory.createPeerConnection(configuration, observer);
    }

    /**
     * Runs {@code last}, which closes what still uses the library, then ends the library and the thread. Waits for it.
     */
    void close(Runnable last) {
        run(() -> {
            guarded(last);
            if (factory != null) factory.dispose();
            if (audio != null) audio.dispose();
        });
        // Runs what is due now, and drops what was to run later.
        thread.shutdown();
        try {
            if (!thread.awaitTermination(PATIENCE, TimeUnit.SECONDS)) thread.shutdownNow();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
