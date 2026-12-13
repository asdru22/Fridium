package io.github.asdru22.fridium.server;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.IntMap;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;
import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.Arena;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Archer;
import io.github.asdru22.fridium.entities.Orc;
import io.github.asdru22.fridium.entities.Warrior;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.ability.ManaSystem;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.combat.DeathSystem;
import io.github.asdru22.fridium.systems.combat.EnemyAttackSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.input.AttackInputSystem;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.input.ShootInputSystem;
import io.github.asdru22.fridium.systems.net.SnapshotSystem;
import io.github.asdru22.fridium.systems.physics.FacingSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import io.github.asdru22.fridium.systems.render.AnimationSystem;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Queue;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

/**
 * The authoritative game, hosted inside the host player's process: its own {@link World}, stepped
 * {@link Network#TICK_RATE} times a second on a thread of its own, and a KryoNet server on localhost that clients
 * join, the host's own client included. The world is only touched on the tick thread: KryoNet's thread hands each
 * message over through {@link #inbox}.
 */
public final class GameServer implements Disposable {
	private static final long TICK_NANOS = TimeUnit.SECONDS.toNanos(1) / Network.TICK_RATE;
	/** Ticks the loop may fall behind before it stops catching up and drops them, after a stall. */
	private static final int MAX_BEHIND = 5;
	/** Where heroes appear, in tiles from the middle of the floor, in join order; later ones reuse them. */
	private static final float[][] SPAWNS = {{0, 0}, {-1, 1}, {1, -1}, {-1, -1}, {1, 1}};

	private final Server server = new Server(Network.WRITE_BUFFER, Network.OBJECT_BUFFER);
	private final Queue<Runnable> inbox = new ConcurrentLinkedQueue<>();
	/** Each client's hero, by connection id. Tick thread only. */
	private final IntMap<Entity> heroes = new IntMap<>();
	private final World world;
	private final SnapshotSystem snapshots;
	private Thread thread;
	private volatile boolean running;
	private int joined;

	public GameServer() {
		var rng = new SplittableRandom();
		// Every floor tile is walkable for now; call nav.setBlocked for obstacles.
		var nav = new NavGrid(Arena.FLOOR_SIZE, Arena.FLOOR_SIZE);
		snapshots = new SnapshotSystem(server);
		world = new World()
				.addSystem(new PlayerInputSystem())
				.addSystem(new ChaseSystem(nav))
				.addSystem(new EnemyAttackSystem(rng))
				.addSystem(new DashSystem())
				.addSystem(new PhysicsSystem())
				.addSystem(new ProjectileSystem(rng))
				.addSystem(new HitReactionSystem())
				.addSystem(new FacingSystem())
				.addSystem(new ManaSystem())
				.addSystem(new AttackInputSystem(rng))
				.addSystem(new ShootInputSystem())
				.addSystem(new ArrowRainSystem(rng))
				.addSystem(new AnimationSystem())
				.addSystem(new DeathSystem())
				.addSystem(snapshots);

		Orc.spawn(world, Arena.CENTER + 3, Arena.CENTER + 3);
		Orc.spawn(world, Arena.CENTER + 3, Arena.CENTER);
		Orc.spawn(world, Arena.CENTER, Arena.CENTER + 5);
	}

	/** Opens the port on localhost and starts ticking. Throws if the port is taken, for instance by another host. */
	public void start() throws IOException {
		Network.register(server.getKryo());
		server.addListener(new Listener() {
			@Override
			public void received(Connection connection, Object message) {
				int id = connection.getID();
				if (message instanceof Protocol.Join join) inbox.add(() -> join(id, join.hero));
				else if (message instanceof Protocol.Input input) inbox.add(() -> input(id, input));
			}

			@Override
			public void disconnected(Connection connection) {
				int id = connection.getID();
				inbox.add(() -> leave(id));
			}
		});
		server.start();
		try {
			server.bind(new InetSocketAddress(Network.HOST, Network.PORT), null);
		} catch (IOException e) {
			server.stop();
			throw e;
		}
		running = true;
		thread = new Thread(this::loop, "Fridium server");
		thread.setDaemon(true);
		thread.start();
	}

	private void loop() {
		long next = System.nanoTime();
		try {
			while (running) {
				for (Runnable r; (r = inbox.poll()) != null; ) r.run();
				world.update(Network.TICK);
				next += TICK_NANOS;
				long wait = next - System.nanoTime();
				if (wait > 0) TimeUnit.NANOSECONDS.sleep(wait);
				else if (-wait > MAX_BEHIND * TICK_NANOS) next = System.nanoTime();
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (RuntimeException e) {
			// Closing the port disconnects every client, which sends them back to the menu instead of freezing.
			Gdx.app.error("Server", "Tick failed, stopping", e);
			running = false;
			server.stop();
		}
	}

	private void join(int connection, NetKind kind) {
		if (heroes.containsKey(connection) || kind == null || !kind.hero()) return;
		var at = SPAWNS[joined++ % SPAWNS.length];
		float f = Arena.CENTER + at[0], g = Arena.CENTER + at[1];
		var hero = kind == NetKind.ARCHER ? Archer.spawn(world, f, g) : Warrior.spawn(world, f, g);
		hero.addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection));
		heroes.put(connection, hero);
		var welcome = new Protocol.Welcome();
		welcome.heroId = snapshots.assignId(hero);
		server.sendToTCP(connection, welcome);
		Gdx.app.log("Server", "Client " + connection + " joined as " + kind);
	}

	private void input(int connection, Protocol.Input input) {
		var hero = heroes.get(connection);
		if (hero != null) hero.getComponent(PlayerInputComponent.class).ifPresent(in -> in.add(input));
	}

	private void leave(int connection) {
		var hero = heroes.remove(connection);
		if (hero != null) world.despawn(hero);
		Gdx.app.log("Server", "Client " + connection + " left");
	}

	/** Stops ticking and closes the port, disconnecting every client. */
	@Override
	public void dispose() {
		running = false;
		if (thread != null) {
			try {
				thread.join(1000);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
		server.stop();
	}
}
