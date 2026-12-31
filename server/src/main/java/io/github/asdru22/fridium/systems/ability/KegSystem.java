package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.KegBlast;
import io.github.asdru22.fridium.combat.KegCast;
import io.github.asdru22.fridium.combat.KegChain;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.ability.KegComponent;
import io.github.asdru22.fridium.components.ability.PlacingKegsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ImpactComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StruckComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.KegUpgrade;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.physics.Sight;
import io.github.asdru22.fridium.physics.Standing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Server side: places the kegs of each {@link PlacingKegsComponent} and runs every {@link KegComponent}: one blows up as
 * its owner strikes it, some as a foe steps on them, and with a {@link KegUpgrade#chains} the owner's others in reach
 * follow one after another, in a {@link KegChain}. One whose time is up, or whose owner died, goes without a blast. Add it
 * after {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem}, which strikes them.
 */
public final class KegSystem implements GameSystem {
    /**
     * Tiles from the middle at which several kegs of one cast stand around it.
     */
    static final float RING = 1.5f;
    /**
     * How near a keg a foe steps on it.
     */
    static final ReachShape STEP_REACH = new Sphere(0.6f);
    /**
     * Seconds after it was placed before a step sets a keg off.
     */
    static final float ARMED_AFTER = 0.5f;
    /**
     * Seconds between two kegs of a chain.
     */
    static final float GAP = 0.15f;
    /**
     * Tiles a blast pushes foes away.
     */
    private static final float PUSH = 0.5f;
    /**
     * Seconds the circle of a blast shows.
     */
    private static final float FLASH = 0.35f;
    /**
     * Seconds of rounding that never cost a tick.
     */
    private static final float EPSILON = 1e-4f;

    private final Ground level;
    private final HitResolver hits;

    public KegSystem(Ground level, HitResolver hits) {
        this.level = level;
        this.hits = hits;
    }

    /**
     * A keg and where it stands.
     */
    private record Stands(Entity e, KegComponent keg, Vector3 at) {
    }

    @Override
    public void update(World world, float delta) {
        place(world);
        goOn(world, delta);
        for (var stands : kegs(world)) run(world, stands, delta);
    }

    /**
     * Every keg there is; a list, as blowing one up spawns entities.
     */
    private static List<Stands> kegs(World world) {
        var kegs = new ArrayList<Stands>();
        world.eachEntity(KegComponent.class, TransformComponent.class, (e, keg, t) -> {
            if (!keg.spent) kegs.add(new Stands(e, keg, t.pos));
        });
        return kegs;
    }

    private void place(World world) {
        var heroes = new ArrayList<Entity>();
        world.eachEntity(PlacingKegsComponent.class, TransformComponent.class, (hero, placing, t) -> heroes.add(hero));
        for (var hero : heroes) {
            var placing = hero.getComponent(PlacingKegsComponent.class).orElseThrow();
            hero.removeComponent(PlacingKegsComponent.class);
            var upgrades = KegUpgrade.of(hero);
            makeRoom(world, hero, upgrades.stream().mapToInt(KegUpgrade::sets).sum());
            var pos = hero.getComponent(TransformComponent.class).orElseThrow().pos;
            var cast = new KegCast(placing.ability().id());
            for (var spot : spots(placing, new Vector2(pos.x, pos.y))) spawn(world, hero, placing, cast, upgrades, spot);
        }
    }

    /**
     * Takes away the oldest kegs of {@code hero}, without a blast, until those of at most {@code others} casts stand.
     * Those about to blow up count no more.
     */
    private static void makeRoom(World world, Entity hero, int others) {
        var casts = new LinkedHashSet<KegCast>();
        var waiting = kegs(world).stream().filter(s -> s.keg.owner == hero && s.keg.waiting())
            .sorted(Comparator.comparingDouble(s -> -s.keg.age)).toList();
        for (var stands : waiting) casts.add(stands.keg.cast);
        var gone = casts.stream().limit(Math.max(0, casts.size() - others)).toList();
        for (var stands : waiting) if (gone.contains(stands.keg.cast)) remove(world, stands);
    }

    /**
     * Where the kegs of one cast stand: where there is room, else a bit nearer to the hero or to their middle. Those around
     * the middle are on the same side of a wall or a higher block as it, where the foes walk that step on them.
     */
    private List<Vector3> spots(PlacingKegsComponent placing, Vector2 hero) {
        var middle = Standing.nearest(level, placing.at(), hero);
        if (middle == null) return List.of();
        int kegs = placing.ability().kegs();
        if (kegs == 1) return List.of(middle);
        var center = new Vector2(middle.x, middle.y);
        var out = new Vector2(center).sub(hero).nor();
        if (out.isZero()) out.set(1, 0);
        var spots = new ArrayList<Vector3>();
        for (int i = 0; i < kegs; i++) {
            var dir = new Vector2(out).rotateDeg(360f * i / kegs);
            float free = Sight.clearFor(level, Hitbox.ACTOR.middle(middle), middle.z, dir.x, dir.y,
                RING + Collision.RADIUS) - Collision.RADIUS;
            spots.add(Standing.nearest(level, dir.scl(Math.max(0, free)).add(center), center));
        }
        return spots;
    }

    private static void spawn(World world, Entity hero, PlacingKegsComponent placing, KegCast cast,
                              List<KegUpgrade> upgrades, Vector3 at) {
        var ability = placing.ability();
        var reach = hero.getComponent(StatsComponent.class).map(ability::reach).orElseGet(() -> new Sphere(ability.reach()));
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(at.x, at.y, at.z))
            .addComponent(KegComponent.class, new KegComponent(hero, ability.hit(hero), HitArea.blow(reach), ability.stepped(),
                ability.seconds(), cast, upgrades))
            .addComponent(StruckComponent.class, new StruckComponent(hero))
            .addComponent(HitboxComponent.class, new HitboxComponent(Hitbox.ACTOR))
            .addComponent(NetKindComponent.class, NetKindComponent.of(Props.KEG, null));
    }

    /**
     * The next keg of each chain blows up, once it is time.
     */
    private void goOn(World world, float delta) {
        Set<KegChain> chains = new LinkedHashSet<>();
        for (var stands : kegs(world)) if (stands.keg.chain != null) chains.add(stands.keg.chain);
        for (var chain : chains) {
            chain.wait -= delta;
            if (chain.wait > EPSILON) continue;
            var next = chain.next.poll();
            if (next == null) continue;
            var keg = next.getComponent(KegComponent.class).orElseThrow();
            if (Combat.alive(keg.owner)) blow(world, new Stands(next, keg, at(next)), 0);
        }
    }

    private static Vector3 at(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private void run(World world, Stands stands, float delta) {
        var keg = stands.keg;
        if (!Combat.alive(keg.owner)) {
            remove(world, stands);
            return;
        }
        // One before it may have set it off this very tick.
        if (!keg.waiting()) return;
        keg.age += delta;
        keg.left -= delta;
        if (stands.e.getComponent(StruckComponent.class).map(s -> s.struck).orElse(false))
            blow(world, stands, at(keg.owner).dst(stands.at));
        else if (keg.stepped && keg.age >= ARMED_AFTER - EPSILON && steppedOn(world, stands)) blow(world, stands, 0);
        else if (keg.left <= EPSILON) remove(world, stands);
    }

    private boolean steppedOn(World world, Stands stands) {
        return world.find(HealthComponent.class, TransformComponent.class, (foe, health, t) ->
            hits.canFollowUp(stands.keg.owner, foe) && STEP_REACH.reaches(HitboxComponent.of(foe).gap(stands.at, t.pos))).isPresent();
    }

    private static void remove(World world, Stands stands) {
        stands.keg.spent = true;
        world.despawn(stands.e);
    }

    /**
     * {@code stands} blows up, struck by its owner from {@code shot} tiles away; 0 if something else set it off.
     */
    private void blow(World world, Stands stands, float shot) {
        var keg = stands.keg;
        if (keg.chain == null) keg.chain = new KegChain();
        remove(world, stands);
        if (keg.upgrades.stream().anyMatch(KegUpgrade::chains)) light(world, stands);
        keg.chain.wait += GAP;
        var blast = new KegBlast(stands.e, keg, new Vector3(stands.at), keg.chain.blown++, keg.chain.next.isEmpty(), shot);
        var reach = keg.reach.shape();
        var hit = keg.hit;
        for (var upgrade : keg.upgrades) {
            reach = upgrade.reaching(blast, reach);
            hit = upgrade.striking(blast, hit);
        }
        hurt(world, blast, keg.reach.with(reach), hit);
        AreaFlash.spawn(world, blast.at(), reach.width(), AreaLook.BLAST, FLASH);
        // Clients show and sound it as a ball of fire that bursts.
        world.spawn().addComponent(ImpactComponent.class,
            new ImpactComponent(ProjectileStyle.FIREBALL, new Vector3(blast.at()), new Vector2()));
        for (var upgrade : keg.upgrades) upgrade.blown(world, blast, reach);
    }

    /**
     * Sets off the other kegs of the same hero that {@code stands} reaches, behind a wall or not, the nearest first: they
     * join its chain.
     */
    private static void light(World world, Stands stands) {
        kegs(world).stream().filter(s -> s.keg.owner == stands.keg.owner && s.keg.waiting()
                && stands.keg.reach.shape().reaches(HitboxComponent.of(s.e).gap(stands.at, s.at)))
            .sorted(Comparator.comparingDouble(s -> stands.at.dst(s.at)))
            .forEach(s -> {
                s.keg.chain = stands.keg.chain;
                s.keg.chain.next.add(s.e);
                // Nothing left to strike, so it is in the way of no arrow.
                s.e.removeComponent(StruckComponent.class);
            });
    }

    private void hurt(World world, KegBlast blast, HitArea reach, Hit hit) {
        var owner = blast.keg().owner;
        var middle = HitboxComponent.middle(blast.self(), blast.at());
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, t) -> {
            if (!hits.canFollowUp(owner, foe) || !reach.reaches(hits, blast.at(), middle, foe, t.pos)) return;
            var away = new Vector2(t.pos.x - blast.at().x, t.pos.y - blast.at().y).nor();
            // Without frames, so that no blast shields a foe from the next.
            if (hits.followUp(owner, foe, hit, away, PUSH) != Hit.Result.LANDED || Combat.alive(foe)) return;
            for (var upgrade : blast.keg().upgrades) upgrade.killed(blast, foe);
        });
        hits.strikeBlocks(world, owner, reach.struck(hits, blast.at(), middle));
    }
}
