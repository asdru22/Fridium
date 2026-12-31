package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntMap;
import com.badlogic.gdx.utils.IntSet;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.ComboComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.audio.ActorSoundsComponent;
import io.github.asdru22.fridium.components.camera.CameraShakeComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.progression.CoinCounterComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.progression.XpCounterComponent;
import io.github.asdru22.fridium.components.render.*;
import io.github.asdru22.fridium.content.heroes.HeroBaseStats;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.*;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.net.sync.StateFields;
import io.github.asdru22.fridium.stats.Stat;

import java.util.EnumMap;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.random.RandomGenerator;

/**
 * Client side: mirrors the server's world. Takes the messages {@link GameClient} received and keeps one replica entity,
 * marked with {@link ReplicaComponent}, per networked server entity, built by {@link ReplicaFactory}.
 * <p>
 * The world is drawn at the moment {@link SnapshotTimeline} keeps, {@link GameClient#interpolationDelay} ticks behind
 * the newest snapshot, interpolating between the two snapshots around it. Hits, heals, projectile impacts and XP dust are shown, and deaths, attacks
 * and dashes played, when the drawn moment reaches the tick they happened on. The client's own hero is the exception:
 * it follows the newest snapshot, and its position comes from {@link PredictionSystem}, fed through its
 * {@link PredictionComponent}. The {@link Protocol.GameSummary} that ends a game goes to whoever shows it, and a {@link Protocol.LevelData}
 * that moves the party to another level to whoever plays it, leaving the messages after either unread. Tiles of the level
 * that change go to {@link LevelSync}, and props that are in no snapshot to {@link PropSync}. Add it first.
 */
public final class NetSyncSystem implements GameSystem {
    /**
     * Upward speed, in tiles per second, a picked up item hops with before it flies to the hero.
     */
    private static final float PICKUP_HOP = 5;
    /**
     * Upward speed, in tiles per second, coins hop with before they fly to the coin counter, and how fast their speed
     * toward it grows, in tiles per second squared.
     */
    private static final float COIN_HOP = 4, COIN_ACCEL = 60;

    private final GameClient client;
    private final ProjectileSprites arrows;
    private final ReplicaFactory factory;
    private final RandomGenerator rng;
    private final IntMap<Entity> replicas = new IntMap<>();
    private final SnapshotTimeline timeline;
    private final LevelSync levels;
    private final PropSync props;
    private final Array<Protocol.HitEvent> pendingHits = new Array<>();
    private final Array<Protocol.HealEvent> pendingHeals = new Array<>();
    private final Array<Protocol.Impact> pendingImpacts = new Array<>();
    private final Array<PendingXp> pendingXp = new Array<>();
    private final IntMap<Protocol.EntityState> before = new IntMap<>();
    private final IntSet present = new IntSet();
    /**
     * Network ids of items and coin piles the own hero picked up, whose replicas fly off on their own: older snapshots still holding
     * them must not bring a replica back. Forgotten once the drawn snapshot no longer has them.
     */
    private final IntSet pickedUp = new IntSet();
    /**
     * Whether what the level held from the start is there: it all appears at once, silently.
     */
    private boolean populated;
    private final Vector3 to = new Vector3();
    private final Vector2 dir = new Vector2();
    /**
     * What each server message does.
     */
    private final MessageHandlers<World> handlers;
    /**
     * What each does besides, for windows over the game ({@link #hear}).
     */
    private final MessageHandlers<World> hearers = new MessageHandlers<>();
    /**
     * Network id of the client's own hero; -1 until the server welcomes us.
     */
    private int heroId = -1;
    /**
     * Which of its bodies that hero is, for its inputs to name; 0 until the server welcomes us.
     */
    private int body;
    /**
     * Whether the server ended the game or sent the party to another level: the messages after that wait for the next
     * screen.
     */
    private boolean leaving;
    /**
     * The client's own hero in the newest snapshot, or null; and the tick of the last snapshot given to prediction.
     */
    private Protocol.EntityState heroNow;
    private int predictedTick = -1;

    /**
     * Mirror of the player's level, XP and coins, which the server reports.
     */
    private final ProgressViewComponent progress;
    /**
     * The HUD's coin counter, and where coins the own hero takes fly to: it.
     */
    private final CoinCounterComponent coins;
    private final FlightTarget coinCounter;
    private final XpCounterComponent xp;

    public NetSyncSystem(GameClient client, LevelSync levels, ClientSprites sprites, RandomGenerator rng,
                         HeroBaseStats baseStats, SkillsComponent skills, InventoryComponent inventory,
                         ProgressViewComponent progress, CoinCounterComponent coins,
                         FlightTarget coinCounter, XpCounterComponent xp, Consumer<Protocol.GameSummary> gameOver,
                         Consumer<String> nextLevel, Consumer<Protocol.CommandReply> commandReply) {
        this.client = client;
        this.levels = levels;
        timeline = new SnapshotTimeline(client.interpolationDelay());
        this.coins = coins;
        this.coinCounter = coinCounter;
        this.progress = progress;
        this.xp = xp;
        this.arrows = sprites.projectiles();
        this.factory = new ReplicaFactory(sprites, rng);
        this.props = new PropSync(factory::spawn);
        this.rng = rng;
        handlers = new MessageHandlers<World>()
            .on(Protocol.Welcome.class, (world, m) -> {
                heroId = m.heroId;
                body = m.body;
            })
            .on(Protocol.Snapshot.class, (world, m) -> timeline.add(m))
            .on(Protocol.TileChanged.class, (world, m) -> levels.received(m))
            .on(Protocol.PropState.class, props::received)
            .on(Protocol.PropGone.class, props::received)
            .on(Protocol.HitEvent.class, (world, m) -> pendingHits.add(m))
            .on(Protocol.HealEvent.class, (world, m) -> pendingHeals.add(m))
            .on(Protocol.Impact.class, (world, m) -> pendingImpacts.add(m))
            .on(Protocol.CastResult.class, this::castResult)
            .on(Protocol.Denied.class, this::denied)
            .on(Protocol.CommandReply.class, (world, m) -> commandReply.accept(m))
            .on(Protocol.SkillState.class, (world, m) -> skills.sync(m.points, m.unlocked))
            .on(Protocol.ProgressState.class, (world, m) -> progress.sync(m))
            .on(Protocol.BaseStatState.class, (world, m) -> sync(baseStats, m))
            .on(Protocol.XpGained.class, (world, m) -> xpGained(m))
            .on(Protocol.InventoryState.class, (world, m) -> inventory.sync(m.cells))
            .on(Protocol.PickedUp.class, (world, m) -> pickedUp(world, m.id))
            .on(Protocol.CoinsGained.class, this::coinsGained)
            .on(Protocol.GameSummary.class, (world, m) -> {
                // What follows is about playing again.
                leaving = true;
                gameOver.accept(m);
            })
            .on(Protocol.LevelData.class, (world, m) -> {
                // What follows belongs to the next level's screen.
                leaving = true;
                nextLevel.accept(m.json);
            });
    }

    private static void sync(HeroBaseStats baseStats, Protocol.BaseStatState state) {
        var changes = new EnumMap<Stat, Double>(Stat.class);
        for (int i = 0; i < state.stats.length; i++) changes.put(state.stats[i], (double) state.values[i]);
        baseStats.replaceChanges(changes);
    }

    /**
     * Gives every server message of exactly class {@code type} to {@code hearer} too, once this system did what it does
     * with it, if anything: how a window over the game gets its own messages.
     *
     * @throws IllegalStateException if {@code type} already has a hearer
     */
    public <M> NetSyncSystem hear(Class<M> type, Consumer<? super M> hearer) {
        hearers.on(type, (world, m) -> hearer.accept(m));
        return this;
    }

    /**
     * What the own hero's inputs name it by ({@link Protocol.Input#body}).
     */
    public int body() {
        return body;
    }

    @Override
    public void update(World world, float delta) {
        receive(world);
        if (timeline.isEmpty()) return;
        timeline.advance(delta);

        var newest = timeline.newest();
        heroNow = null;
        for (var s : newest.entities) if (s.id == heroId) heroNow = s;
        apply(world, timeline.from(), timeline.to(), timeline.alpha(), delta);
        predictedTick = newest.tick;

        float drawn = timeline.renderTick();
        levels.show(world, drawn);
        props.show(world, drawn);
        while (!pendingHits.isEmpty() && pendingHits.first().tick <= drawn) showHit(world, pendingHits.removeIndex(0));
        while (!pendingHeals.isEmpty() && pendingHeals.first().tick <= drawn)
            showHeal(world, pendingHeals.removeIndex(0));
        while (!pendingImpacts.isEmpty() && pendingImpacts.first().tick <= drawn)
            showImpact(world, pendingImpacts.removeIndex(0));
        while (!pendingXp.isEmpty() && pendingXp.first().message.tick <= drawn) showXp(world, pendingXp.removeIndex(0));
    }

    private void receive(World world) {
        for (Object m; !leaving && (m = client.poll()) != null; ) {
            handlers.handle(world, m);
            hearers.handle(world, m);
        }
    }

    /**
     * Spawns, moves and despawns replicas to match the moment {@code alpha} of the way from {@code a} to {@code b}.
     */
    private void apply(World world, Protocol.Snapshot a, Protocol.Snapshot b, float alpha, float delta) {
        before.clear();
        for (var s : a.entities) before.put(s.id, s);
        present.clear();
        for (var s : b.entities) {
            present.add(s.id);
            if (pickedUp.contains(s.id)) continue;
            var e = replicas.get(s.id);
            if (e == null) {
                replicas.put(s.id, e = factory.spawn(world, s, heroId));
                if (populated) WorldSound.playAt(world, factory.arrival(s.kind, s.look), e);
            }
            follow(world, e, before.get(s.id, s), s, alpha, delta);
        }
        var picked = pickedUp.iterator();
        while (picked.hasNext) if (!present.contains(picked.next())) picked.remove();
        var entries = replicas.entries();
        while (entries.hasNext()) {
            var entry = entries.next();
            if (present.contains(entry.key)) continue;
            entry.value.getComponent(ReplicaComponent.class)
                .ifPresent(r -> WorldSound.playAt(world, factory.departure(r.kind, r.look), entry.value));
            world.despawn(entry.value);
            entries.remove();
        }
        populated = true;
    }

    private void follow(World world, Entity e, Protocol.EntityState a, Protocol.EntityState drawn, float alpha, float delta) {
        var t = e.getComponent(TransformComponent.class).orElseThrow();
        var v = e.getComponent(VelocityComponent.class).orElseThrow().v;
        var prediction = e.getComponent(PredictionComponent.class);
        var replica = e.getComponent(ReplicaComponent.class).orElseThrow();
        // After a respawn the old hero keeps its prediction until it leaves the drawn snapshots; only the current one
        // follows the newest state.
        boolean predicted = prediction.isPresent() && heroNow != null && replica.id == heroId;
        // The own hero skips the delay; prediction moves it, from the newest state.
        var b = predicted ? heroNow : drawn;
        if (predicted) {
            var p = prediction.get();
            p.serverPos.set(b.f, b.g, b.h);
            p.serverVel.set(b.vf, b.vg, b.vh);
            p.serverFacing = FacingComponent.Direction.of(b.facing);
            p.ack = b.inputSeq;
            p.serverDashLeft = b.dashLeft;
            p.serverAirJumps = b.airJumpsUsed;
            p.fresh |= predictedTick != timeline.newest().tick;
            if (!p.started) {
                p.started = true;
                p.pos.set(p.serverPos);
                t.pos.set(p.serverPos);
            }
        } else {
            t.pos.set(a.f, a.g, a.h).lerp(to.set(b.f, b.g, b.h), alpha);
            v.set(a.vf, a.vg, a.vh).lerp(to.set(b.vf, b.vg, b.vh), alpha);
            e.getComponent(FacingComponent.class).ifPresent(f -> f.direction = FacingComponent.Direction.of(b.facing));
        }
        // The newest state has no later one to blend toward: a and alpha are of the older pair the others are drawn from.
        for (var field : StateFields.ALL) field.read(e, predicted ? b : a, b, predicted ? 1 : alpha);
        StateSounds.follow(world, e, b, t.pos);

        if (b.attackSeq != replica.attackSeq) {
            replica.attackSeq = b.attackSeq;
            e.getComponent(AnimatorComponent.class).ifPresent(anim -> anim.play(AnimatorComponent.Action.ATTACK));
            e.getComponent(ActorSoundsComponent.class).map(s -> s.sounds().attack())
                .ifPresent(attack -> WorldSound.play(world, attack, t.pos));
        }
        if (b.dying && !replica.dying) {
            replica.dying = true;
            e.addComponent(DyingComponent.class, new DyingComponent());
            Dust.deathBurst(world, t.pos, rng);
            e.getComponent(ActorSoundsComponent.class)
                .ifPresent(s -> WorldSound.play(world, s.sounds().death(), t.pos));
        }
        e.getComponent(DyingComponent.class).ifPresent(d -> d.tick(delta));
        // The server only marks dash ticks on the floor as dusty, so a dash through the air leaves none.
        if (b.dashDust && !dir.set(v.x, v.y).isZero()) Dust.dashTrail(world, t.pos, dir.nor(), rng);
        // An arrow stuck in the floor has no velocity and keeps pointing the way it fell.
        e.getComponent(ProjectileVisualComponent.class).ifPresent(arrow -> {
            if (!v.isZero()) arrow.along().set(v);
        });
    }

    /**
     * The replica of the entity with network id {@code id}, if it is drawn.
     */
    private Optional<Entity> replica(int id) {
        return Optional.ofNullable(replicas.get(id));
    }

    /**
     * The own hero's replica; empty while it is dead.
     */
    private Optional<Entity> ownHero() {
        return replica(heroId);
    }

    private void showHit(World world, Protocol.HitEvent h) {
        replica(h.targetId).ifPresent(target -> showHit(world, target, h));
    }

    private static void showHit(World world, Entity target, Protocol.HitEvent h) {
        target.getOrAdd(HitFlashComponent.class, HitFlashComponent::new).trigger(Combat.FLASH);
        target.getComponent(OverheadBarComponent.class).ifPresent(OverheadBarComponent::reveal);
        // Only looks drawn with a hit animation flinch; the others just flash.
        if (target.getComponent(VisualComponent.class).filter(v -> v.has(AnimatorComponent.Action.HIT)).isPresent())
            target.getComponent(AnimatorComponent.class).ifPresent(a -> a.play(AnimatorComponent.Action.HIT));
        if (target.hasComponent(CameraTargetComponent.class))
            target.getOrAdd(CameraShakeComponent.class, CameraShakeComponent::new).trigger(Combat.SHAKE, Combat.SHAKE_TIME);
        var hit = new Hit(h.amount, h.crit, h.kind, h.result);
        var pos = target.getComponent(TransformComponent.class).orElseThrow().pos;
        target.getComponent(ActorSoundsComponent.class).ifPresent(s -> HitSounds.play(world, hit, s.sounds(), pos));
        if (h.yours) DamagePopups.show(world, target, hit);
    }

    private void showHeal(World world, Protocol.HealEvent h) {
        replica(h.targetId).ifPresent(target -> {
            if (h.amount > 0) DamagePopups.showHeal(world, target, h.amount);
            WorldSound.playAt(world, Sounds.LIFE_HEAL, target);
        });
    }

    /**
     * Holds the XP back from the HUD until its dust lands. Runs before the {@link Protocol.ProgressState} that follows,
     * so {@link #progress} still tells whether the hero is at the level cap, where the XP is lost.
     */
    private void xpGained(Protocol.XpGained m) {
        boolean counted = progress.level < LevelCurve.MAX_LEVEL;
        if (counted) xp.launched(m.amount);
        pendingXp.add(new PendingXp(m, counted));
    }

    /**
     * XP dust rises from where the mob died and drifts into the own hero; none if the hero is dead, as the XP is given
     * anyway, and the HUD counts it at once.
     */
    private void showXp(World world, PendingXp pending) {
        var x = pending.message;
        IntConsumer landed = pending.counted ? xp::landed : amount -> {
        };
        ownHero().ifPresentOrElse(
            hero -> {
                XpDust.spawn(world, new Vector3(x.f, x.g, x.h), x.amount, hero, rng, landed);
                WorldSound.playAt(world, Sounds.LOOT_XP, hero);
            },
            () -> landed.accept(x.amount));
    }

    private void showImpact(World world, Protocol.Impact i) {
        arrows.look(ProjectileStyle.valueOf(i.look)).impact(world, new Vector3(i.f, i.g, i.h), new Vector2(i.df, i.dg), rng);
    }

    /**
     * The own hero took the item with network id {@code id}: its replica stops following snapshots, can no longer be
     * hovered or clicked, and flies to the hero ({@link io.github.asdru22.fridium.systems.render.world.FlightSystem}).
     */
    private void pickedUp(World world, int id) {
        var taken = replicas.remove(id);
        if (taken == null) return;
        pickedUp.add(id);
        var hero = ownHero();
        if (hero.isEmpty()) {
            world.despawn(taken);
            return;
        }
        WorldSound.playAt(world, Sounds.LOOT_ITEM, taken);
        flyToHero(taken, hero.get());
    }

    private static void flyToHero(Entity item, Entity hero) {
        item.removeComponent(ReplicaComponent.class);
        item.removeComponent(ItemLabelComponent.class);
        item.removeComponent(HoverTargetComponent.class);
        item.removeComponent(LightBeamComponent.class);
        item.addComponent(FlightComponent.class,
            new FlightComponent(FlightTarget.entity(hero), new Vector3(0, 0, PICKUP_HOP)));
    }

    /**
     * The own hero took a pile of coins: its replica stops following snapshots and flies up to the coin counter, which
     * counts the coins once they land. Without a replica to fly, the counter shows them at once.
     */
    private void coinsGained(World world, Protocol.CoinsGained m) {
        var pile = m.id < 0 ? null : replicas.remove(m.id);
        if (pile == null) return;
        pickedUp.add(m.id);
        WorldSound.playAt(world, Sounds.LOOT_COINS, pile);
        pile.removeComponent(ReplicaComponent.class);
        pile.removeComponent(ShadowComponent.class);
        pile.getComponent(VisualComponent.class).ifPresent(v -> pile.addComponent(VisualComponent.class,
            new VisualComponent(v.clips(), VisualComponent.OVERLAY, v.outlined())));
        var flight = new FlightComponent(coinCounter, new Vector3(0, 0, COIN_HOP), 0, COIN_ACCEL);
        int amount = m.amount;
        coins.launched(amount);
        flight.onEnd = () -> coins.landed(amount);
        pile.addComponent(FlightComponent.class, flight);
    }

    private void castResult(World world, Protocol.CastResult r) {
        if (r.outcome.failed) refused(world);
        ownCombo().ifPresent(c -> {
            if (r.outcome.failed) c.denials++;
            c.show(CastResultText.of(r), r.outcome.failed);
        });
    }

    /**
     * Shows why the server refused what the player tried, where a refused cast shows.
     */
    private void denied(World world, Protocol.Denied d) {
        if (d.reason == null) return;
        refused(world);
        ownCombo().ifPresent(c -> c.show(Text.get(d.reason), true));
    }

    /**
     * The sound of something the player tried and may not do.
     */
    private void refused(World world) {
        ownHero().ifPresent(hero -> WorldSound.playAt(world, Sounds.UI_REFUSED, hero));
    }

    /**
     * Where the own hero shows cast results and refusals; empty while it is dead.
     */
    private Optional<ComboComponent> ownCombo() {
        return ownHero().flatMap(hero -> hero.getComponent(ComboComponent.class));
    }

    /**
     * XP waiting for its tick to be drawn; {@code counted} unless the hero could not gain it.
     */
    private record PendingXp(Protocol.XpGained message, boolean counted) {
    }
}
