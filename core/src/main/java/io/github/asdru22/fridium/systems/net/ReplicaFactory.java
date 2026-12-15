package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.*;
import io.github.asdru22.fridium.components.render.*;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.ProjectileSprites;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.entities.InventorySprites;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.random.RandomGenerator;

/**
 * Client side: builds the replica entity for a server entity, with the visuals its {@link NetKind} needs: sprites,
 * shadows and health bars. The client's own hero also gets the camera, mouse aim, combo state and what
 * {@link PredictionSystem} moves it with. A projectile plays its look's launch effect where it appears. {@link NetSyncSystem} keeps
 * the replicas in step with snapshots.
 */
final class ReplicaFactory {
    private final CharacterSprites sprites;
    private final ProjectileSprites arrows;
    private final InventorySprites items;
    private final RandomGenerator rng;
    private final Vector3 vel = new Vector3();
    private final Vector2 dir = new Vector2();

    ReplicaFactory(CharacterSprites characters, ProjectileSprites projectiles, InventorySprites items,
                   RandomGenerator rng) {
        this.sprites = characters;
        this.arrows = projectiles;
        this.items = items;
        this.rng = rng;
    }

    /**
     * Spawns the replica of {@code s}; {@code heroId} is the network id of the client's own hero.
     */
    Entity spawn(World world, Protocol.EntityState s, int heroId) {
        var e = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(s.f, s.g, s.h))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(ReplicaComponent.class, new ReplicaComponent(s.id, s.kind, s.attackSeq));
        switch (s.kind) {
            case HERO -> hero(e, s, s.id == heroId);
            case ACTOR -> actor(e, s, Enemies.byId(s.look).look()).addComponent(HealthBarComponent.class, new HealthBarComponent())
                .addComponent(EffectIconsComponent.class, new EffectIconsComponent());
            case PROJECTILE -> {
                var style = ProjectileStyle.valueOf(s.look);
                var sprite = new AtlasSprite(arrows.pointingAlong(style, vel.set(s.vf, s.vg, s.vh)));
                sprite.setScale(s.scale);
                if (!dir.set(s.vf, s.vg).isZero())
                    arrows.look(style).launched(world, new Vector3(s.f, s.g, s.h), dir.nor(), rng);
                e.addComponent(ProjectileVisualComponent.class, new ProjectileVisualComponent(sprite, style))
                    .addComponent(GroundDepthComponent.class, new GroundDepthComponent())
                    .addComponent(ShadowComponent.class, new ShadowComponent(3.6f * s.scale, Iso.FEET))
                    .addComponent(VisualComponent.class,
                        VisualComponent.of(new Animation<>(1f, Array.with(sprite)), VisualComponent.ACTOR));
            }
            case AREA -> e.addComponent(AreaIndicatorComponent.class, new AreaIndicatorComponent(s.radius));
            case ITEM -> {
                var def = Items.get(s.look);
                var sprite = new AtlasSprite(items.item(def));
                e.addComponent(ItemLabelComponent.class, new ItemLabelComponent(def.name()))
                    .addComponent(GroundDepthComponent.class, new GroundDepthComponent())
                    .addComponent(ShadowComponent.class, new ShadowComponent(6, Iso.FEET))
                    .addComponent(VisualComponent.class,
                        VisualComponent.of(new Animation<>(1f, Array.with(sprite)), VisualComponent.ACTOR));
            }
            case CHEST -> e.addComponent(GroundDepthComponent.class, new GroundDepthComponent())
                .addComponent(ShadowComponent.class, new ShadowComponent(12, Iso.FEET))
                .addComponent(VisualComponent.class,
                    VisualComponent.of(new Animation<>(1f, Array.with(new AtlasSprite(items.chest()))), VisualComponent.ACTOR));
        }
        return e;
    }

    private void hero(Entity e, Protocol.EntityState s, boolean own) {
        actor(e, s, Heroes.of(HeroClass.valueOf(s.look)).look()).addComponent(ManaComponent.class, new ManaComponent(s.maxMana));
        if (!own) {
            e.addComponent(HealthBarComponent.class, new HealthBarComponent())
                .addComponent(EffectIconsComponent.class, new EffectIconsComponent());
            return;
        }
        e.addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(CameraTargetComponent.class, new CameraTargetComponent())
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(MouseAimComponent.class, new MouseAimComponent())
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            // What PredictionSystem moves it with; the values match the server's Hero.
            .addComponent(PredictionComponent.class, new PredictionComponent())
            .addComponent(WasdMovementComponent.class, new WasdMovementComponent(Hero.SPEED))
            .addComponent(JumpComponent.class, new JumpComponent(Hero.JUMP_SPEED))
            .addComponent(GravityComponent.class, new GravityComponent(Hero.GRAVITY));
    }

    private Entity actor(Entity e, Protocol.EntityState s, SpriteRef look) {
        if (s.level > 0) e.addComponent(LevelComponent.class, new LevelComponent(s.level));
        return e.addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.of(s.facing)))
            .addComponent(HealthComponent.class, new HealthComponent(s.maxHealth))
            .addComponent(AnimatorComponent.class, new AnimatorComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(9, 3))
            .addComponent(VisualComponent.class, sprites.visual(look));
    }
}
