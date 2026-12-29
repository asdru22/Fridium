package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.ability.ComboComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.audio.ActorSoundsComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.PredictionComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.components.render.MapMarkComponent;
import io.github.asdru22.fridium.components.render.OverheadBarComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.render.MapMark;
import io.github.asdru22.fridium.render.TeamLooks;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;

/**
 * {@link NetKind#HERO}: another player's hero gets a health bar and effect icons; the client's own hero gets the
 * camera, mouse aim, combo state and what {@link PredictionSystem} moves it with instead, since the HUD shows the rest.
 */
final class HeroVisuals implements ReplicaVisuals {
    private final ActorVisuals actors;

    HeroVisuals(ActorVisuals actors) {
        this.actors = actors;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        var def = Heroes.of(HeroClass.valueOf(s.look));
        actors.add(e, s, def.look())
            // The player has to notice the hits its own hero takes.
            .addComponent(ActorSoundsComponent.class,
                new ActorSoundsComponent(own ? def.sounds().hurtBy(Sounds.COMBAT_HURT) : def.sounds()))
            .addComponent(ManaComponent.class, new ManaComponent(s.maxMana))
            .addComponent(MapMarkComponent.class, new MapMarkComponent(own ? MapMark.OWN_HERO : MapMark.TEAMMATE));
        if (!own) {
            e.addComponent(OverheadBarComponent.class, new OverheadBarComponent(TeamLooks.health(s.team)))
                .addComponent(EffectIconsComponent.class, new EffectIconsComponent());
            return;
        }
        e.addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(CameraTargetComponent.class, new CameraTargetComponent())
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(MouseAimComponent.class, new MouseAimComponent())
            .addComponent(ComboComponent.class, new ComboComponent())
            .addComponent(EffectIconsComponent.class, new EffectIconsComponent())
            // What PredictionSystem moves it with: the server's speeds, kept up to date by MovementField.
            .addComponent(PredictionComponent.class, new PredictionComponent())
            .addComponent(WasdMovementComponent.class, new WasdMovementComponent(s.moveSpeed))
            .addComponent(JumpComponent.class, new JumpComponent(s.jumpSpeed))
            .addComponent(GravityComponent.class, new GravityComponent(Hero.GRAVITY));
    }

    @Override
    public SoundRef arrival() {
        return Sounds.LIFE_REVIVE;
    }
}
