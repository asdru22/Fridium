package io.github.asdru22.fridium.client.discovery;

import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.Log;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Supplier;

/**
 * Looks for hosted games on this computer and on every other one of the player's Tailscale network, over and over until
 * disposed, on threads of its own. Games show up as they answer and go once they stop answering.
 */
public final class GameFinder implements Disposable {
    /**
     * Milliseconds between two searches.
     */
    private static final long PAUSE = 3000;
    /**
     * Computers asked at the same time.
     */
    private static final int AT_ONCE = 16;

    private final Supplier<TailscaleStatus> tailscale;
    private final GameProbe probe;
    private final ExecutorService probes = Executors.newFixedThreadPool(AT_ONCE, GameFinder::daemon);
    private final Thread searching = daemon(this::run);
    /**
     * By address, in the order they were found, so rows keep their place. Guarded by itself.
     */
    private final Map<InetAddress, FoundGame> games = new LinkedHashMap<>();
    private volatile TailscaleStatus.State state;

    public GameFinder(Supplier<TailscaleStatus> tailscale, GameProbe probe) {
        this.tailscale = tailscale;
        this.probe = probe;
    }

    private static Thread daemon(Runnable task) {
        var thread = new Thread(task, "Game finder");
        thread.setDaemon(true);
        return thread;
    }

    /**
     * Starts searching. Call once.
     */
    public void start() {
        searching.start();
    }

    /**
     * The games that answer now, in the order they were found.
     */
    public List<FoundGame> games() {
        synchronized (games) {
            return new ArrayList<>(games.values());
        }
    }

    /**
     * Whether this computer is on a Tailscale network; null until that is known.
     */
    public TailscaleStatus.State tailscale() {
        return state;
    }

    private void run() {
        try {
            while (true) {
                search();
                Thread.sleep(PAUSE);
            }
        } catch (InterruptedException | RejectedExecutionException e) {
            // Disposed.
        }
    }

    /**
     * Asks every computer once, and returns when all have answered or timed out.
     */
    void search() throws InterruptedException {
        // This computer first, without waiting for Tailscale.
        var asked = new LinkedHashMap<InetAddress, Future<?>>();
        ask(InetAddress.getLoopbackAddress(), asked);
        var status = tailscale.get();
        state = status.state();
        for (var peer : new LinkedHashSet<>(status.peers())) ask(peer, asked);
        for (var answer : asked.values()) {
            try {
                answer.get();
            } catch (ExecutionException e) {
                Log.error("Finder", "Asking for a game failed", e.getCause());
            }
        }
        synchronized (games) {
            games.keySet().retainAll(asked.keySet());
        }
    }

    private void ask(InetAddress address, Map<InetAddress, Future<?>> asked) {
        asked.put(address, probes.submit(() -> {
            var info = probe.ask(address);
            synchronized (games) {
                if (info.isPresent()) games.put(address, new FoundGame(address, info.get()));
                else games.remove(address);
            }
        }));
    }

    @Override
    public void dispose() {
        searching.interrupt();
        probes.shutdownNow();
    }
}
