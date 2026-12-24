package io.github.asdru22.fridium.net;

import com.esotericsoftware.kryo.Kryo;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.text.Txt;

/**
 * Settings both the server and its clients share, and the KryoNet registration of every {@link Protocol} message.
 * Only localhost for now: the server binds to {@link #HOST} alone, so other machines cannot join.
 */
public final class Network {
    public static final String HOST = "127.0.0.1";
    /**
     * TCP port; the {@code fridium.port} system property overrides it, to host two games on one machine.
     */
    public static final int PORT = Integer.getInteger("fridium.port", 54555);
    /**
     * Server simulation steps per second.
     */
    public static final int TICK_RATE = 60;
    /**
     * Seconds of one server step.
     */
    public static final float TICK = 1f / TICK_RATE;
    /**
     * Server ticks between snapshots: 1 sends one every tick, cheap over localhost.
     */
    public static final int SNAPSHOT_EVERY = 1;
    /**
     * Ticks the client draws behind the newest snapshot, so it nearly always has a newer one to interpolate toward.
     * Higher hides more jitter but delays everything on screen, the player's own hero included.
     */
    public static final float INTERPOLATION_DELAY = 2 * SNAPSHOT_EVERY;
    /**
     * KryoNet buffer sizes in bytes. A whole snapshot, and the level's JSON, must fit in the object buffer.
     */
    public static final int WRITE_BUFFER = 256 * 1024;
    public static final int OBJECT_BUFFER = 128 * 1024;
    /**
     * Milliseconds a client waits for the host to answer.
     */
    public static final int CONNECT_TIMEOUT = 3000;

    private Network() {
    }

    /**
     * Registers every message class. Call on both ends, in the same order, before connecting.
     */
    public static void register(Kryo kryo) {
        kryo.register(NetKind.class);
        kryo.register(HeroClass.class);
        kryo.register(Hit.Kind.class);
        kryo.register(Hit.Result.class);
        kryo.register(Team.class);
        kryo.register(Protocol.LevelData.class);
        kryo.register(Protocol.Join.class);
        kryo.register(HeroClass[].class);
        kryo.register(Protocol.Refused.class);
        kryo.register(Protocol.RoomState.class);
        kryo.register(Protocol.PickHero.class);
        kryo.register(Protocol.StartMatch.class);
        kryo.register(Protocol.LeaveBehind.class);
        kryo.register(Protocol.Welcome.class);
        kryo.register(Protocol.Input.class);
        kryo.register(Protocol.EntityState.class);
        kryo.register(Protocol.EntityState[].class);
        kryo.register(Protocol.Snapshot.class);
        kryo.register(Protocol.HitEvent.class);
        kryo.register(Protocol.HealEvent.class);
        kryo.register(Protocol.Impact.class);
        kryo.register(Protocol.CastResult.class);
        kryo.register(Protocol.CastResult.Outcome.class);
        kryo.register(Protocol.UnlockSkill.class);
        kryo.register(String[].class);
        kryo.register(float[].class);
        kryo.register(Protocol.SkillState.class);
        kryo.register(Protocol.ProgressState.class);
        kryo.register(Protocol.XpGained.class);
        kryo.register(Protocol.MoveItem.class);
        kryo.register(Protocol.Interact.class);
        kryo.register(int[].class);
        kryo.register(Protocol.ItemData.class);
        kryo.register(Protocol.ItemData[].class);
        kryo.register(Protocol.InventoryState.class);
        kryo.register(Protocol.PickedUp.class);
        kryo.register(Protocol.CoinsGained.class);
        kryo.register(Protocol.SellItem.class);
        kryo.register(Protocol.DropItem.class);
        kryo.register(AwardKind.class);
        kryo.register(Protocol.PlayerSummary.class);
        kryo.register(Protocol.PlayerSummary[].class);
        kryo.register(Protocol.Award.class);
        kryo.register(Protocol.Award[].class);
        kryo.register(Protocol.GameSummary.class);
        kryo.register(Txt.class);
        kryo.register(Protocol.Denied.class);
        kryo.register(Protocol.Command.class);
        kryo.register(Protocol.CommandReply.class);
    }
}
