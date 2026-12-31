package io.github.asdru22.fridium.net;

import com.esotericsoftware.kryo.Kryo;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.strings.Txt;

/**
 * Settings both the server and its clients share, and the Kryo registration of every {@link Protocol} message.
 * Players join from the host's own computer over TCP, or from others over WebRTC
 * ({@link io.github.asdru22.fridium.net.rtc.RtcAcceptor}).
 */
public final class Network {
    /**
     * TCP port on this computer; the {@code fridium.port} system property overrides it, to host two games on one machine.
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
     * Server ticks between snapshots. The host uploads each one to every player over its home connection, so not every
     * tick: interpolation fills the gaps.
     */
    public static final int SNAPSHOT_EVERY = 2;
    /**
     * Ticks the client draws behind the newest snapshot, so it nearly always has a newer one to interpolate toward.
     * Higher hides more jitter but delays everything on screen but the player's own hero. The host's own computer has
     * no jitter to hide; over the internet snapshots come unevenly.
     */
    public static final float LOCAL_DELAY = SNAPSHOT_EVERY + 1, REMOTE_DELAY = 6;
    /**
     * Seconds a mob's announced attack is wound up for longer than players are meant to see it: clients of a friend's
     * game draw mobs this far behind the newest snapshot, which may itself be one late, while heroes are hit where the
     * server has them now.
     */
    public static final float DRAWN_LATE = (REMOTE_DELAY + SNAPSHOT_EVERY) * TICK;
    /**
     * KryoNet buffer sizes in bytes. A whole snapshot, and the level's JSON, must fit in the object buffer: a
     * generated level of 200 by 200 tiles takes up to about 170 KB.
     */
    public static final int WRITE_BUFFER = 1024 * 1024;
    public static final int OBJECT_BUFFER = 512 * 1024;

    private Network() {
    }

    /**
     * Registers every message class. Call on both ends, in the same order, before connecting.
     * <p>
     * The first four are how copies of different versions tell each other so ({@link WireVersion}): keep them first, in
     * this order, and their fields as they are.
     */
    public static void register(Kryo kryo) {
        kryo.register(Protocol.Probe.class);
        kryo.register(Protocol.GameInfo.class);
        kryo.register(Protocol.Join.class);
        kryo.register(Protocol.Refused.class);
        kryo.register(NetKind.class);
        kryo.register(HeroClass.class);
        kryo.register(Hit.Kind.class);
        kryo.register(Hit.Result.class);
        kryo.register(Team.class);
        kryo.register(Protocol.LevelData.class);
        kryo.register(Protocol.TileChanged.class);
        kryo.register(HeroClass[].class);
        kryo.register(Protocol.RoomState.class);
        kryo.register(Protocol.PickHero.class);
        kryo.register(Protocol.StartMatch.class);
        kryo.register(Protocol.PlayAgain.class);
        kryo.register(Protocol.LeaveBehind.class);
        kryo.register(Protocol.Welcome.class);
        kryo.register(Protocol.Input.class);
        kryo.register(Protocol.EntityState.class);
        kryo.register(Protocol.EntityState[].class);
        kryo.register(Protocol.Snapshot.class);
        kryo.register(Protocol.PropState.class);
        kryo.register(Protocol.PropGone.class);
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
        kryo.register(Stat.class);
        kryo.register(Stat[].class);
        kryo.register(Protocol.BaseStatState.class);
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
        kryo.register(Protocol.NpcVisit.class);
        kryo.register(Protocol.LeaveNpc.class);
        kryo.register(Protocol.StockState.class);
        kryo.register(Protocol.BuyItem.class);
        kryo.register(Protocol.BuyOffer.class);
        kryo.register(Protocol.SmithState.class);
        kryo.register(Protocol.RaiseItem.class);
        kryo.register(Protocol.ResetSkills.class);
    }
}
