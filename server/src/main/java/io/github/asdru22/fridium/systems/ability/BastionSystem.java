package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.StruckArea;
import io.github.asdru22.fridium.combat.perks.Cover;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.ability.BastionComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: every ally standing behind a hero with a {@link BastionComponent}, on the side away from its aim, holds a
 * {@link Cover}, and loses it on leaving, or when the guard ends or its hero dies. Totems get none: nothing shields them.
 * Worked out anew each tick. A guard that is over bursts: foes around the hero take their share of what was blocked,
 * even one hit a moment ago, such as by the attack that ended it. Add it after
 * {@link io.github.asdru22.fridium.systems.combat.EffectRuleSystem}, which ends guards, and before the systems that
 * deal hits.
 */
public final class BastionSystem implements GameSystem {
    /**
     * What covers are held under in {@link PerksComponent}.
     */
    private static final Object KEY = BastionSystem.class;
    /**
     * Tiles the burst pushes foes away.
     */
    private static final float KNOCKBACK = 0.5f;
    /**
     * Seconds the circle of the burst shows on the floor.
     */
    private static final float FLASH_SECONDS = 0.6f;

    private final HitResolver hits;
    private final Targeting targets = new Targeting();
    private final List<Guard> up = new ArrayList<>(), over = new ArrayList<>();

    public BastionSystem(HitResolver hits) {
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        up.clear();
        over.clear();
        world.eachEntity(BastionComponent.class, TransformComponent.class, (hero, bastion, t) -> {
            if (!Combat.alive(hero)) return;
            var dir = hero.getComponent(AimComponent.class).map(aim -> aim.dir).orElseGet(Vector2::new);
            (bastion.over ? over : up).add(new Guard(hero, bastion, t.pos, dir));
        });
        world.eachEntity(TeamComponent.class, TransformComponent.class, (ally, team, t) ->
            up.stream().filter(guard -> guard.covers(ally, t.pos)).findFirst().ifPresentOrElse(
                guard -> ally.getOrAdd(PerksComponent.class, () -> new PerksComponent(List.of()))
                    .add(KEY, new Cover(guard.bastion)),
                () -> ally.getComponent(PerksComponent.class).ifPresent(perks -> perks.remove(KEY))));
        for (var guard : over) burst(world, guard);
    }

    private void burst(World world, Guard guard) {
        guard.hero.removeComponent(BastionComponent.class);
        double damage = guard.bastion.bastion.burst(guard.bastion.blocked, Combat.strength(guard.hero));
        if (damage <= 0) return;
        var reach = guard.bastion.bastion.reach();
        var middle = HitboxComponent.middle(guard.hero, guard.at);
        var hit = new Hit(damage, false, Hit.Kind.MAGIC);
        targets.refresh(world);
        targets.eachHostile(guard.hero, middle, reach, foe -> {
            if (!hits.canFollowUp(guard.hero, foe)) return;
            var pos = foe.getComponent(TransformComponent.class).orElseThrow().pos;
            var away = new Vector2(pos.x - guard.at.x, pos.y - guard.at.y);
            hits.followUp(guard.hero, foe, hit, away.isZero() ? guard.dir : away, KNOCKBACK);
        });
        hits.strikeBlocks(world, guard.hero, StruckArea.around(middle, reach));
        AreaFlash.spawn(world, guard.at, reach.width(), AreaLook.DANGER, FLASH_SECONDS);
    }

    /**
     * A hero's guard, where it stands and the way it is held.
     */
    private record Guard(Entity hero, BastionComponent bastion, Vector3 at, Vector2 dir) {
        boolean covers(Entity ally, Vector3 pos) {
            if (ally == hero || ally.hasComponent(TotemComponent.class) || !HitResolver.allied(hero, ally)) return false;
            return bastion.bastion.cover().reaches(HitboxComponent.of(ally).gap(HitboxComponent.middle(hero, at), pos))
                && dir.dot(pos.x - at.x, pos.y - at.y) <= 0;
        }
    }
}
