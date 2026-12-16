package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.ArtefactCooldownComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: uses the worn artefact of each hero whose player pressed the artefact key
 * ({@link PlayerInputComponent#artefacts}). Only an artefact with an {@link ItemDef.Activation} does anything, and only
 * once its {@link ArtefactCooldownComponent} has run out, which takes the artefact's cooldown less the wearer's
 * {@link io.github.asdru22.fridium.stats.Stat#ARTEFACT_COOLDOWN} ({@link Combat#artefactCooldown}); a press it cannot
 * act on is dropped. An aimed artefact first turns its wearer toward the aim. Counts every cooldown down. Add it after
 * {@link io.github.asdru22.fridium.systems.input.PlayerInputSystem}.
 */
public final class ArtefactSystem implements GameSystem {
    private final HitResolver hits;
    private final Targeting targets = new Targeting();
    /**
     * Uses found this tick, made after iterating because they may spawn entities.
     */
    private final List<Due> due = new ArrayList<>();

    public ArtefactSystem(HitResolver hits) {
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.each(ArtefactCooldownComponent.class, c -> c.left = Math.max(0, c.left - delta));
        world.eachEntity(PlayerInputComponent.class, (e, in) -> {
            boolean pressed = in.artefacts > 0;
            in.artefacts = 0;
            if (!pressed || !Combat.alive(e)) return;
            var artefact = activeArtefact(e);
            if (artefact == null) return;
            boolean ready = e.getComponent(ArtefactCooldownComponent.class)
                .map(ArtefactCooldownComponent::ready).orElse(true);
            if (ready) due.add(new Due(e, artefact, new Vector2(in.aim)));
        });
        if (due.isEmpty()) return;
        targets.refresh(world);
        for (var d : due) use(world, d);
        due.clear();
    }

    /**
     * The artefact {@code hero} wears if it can be used, or null if it wears none or a passive one.
     */
    private static ItemDef activeArtefact(Entity hero) {
        return hero.getComponent(InventoryComponent.class)
            .map(inventory -> inventory.equipped(EquipSlot.ARTEFACT))
            .map(ItemInstance::def)
            .filter(def -> def.activation() != null)
            .orElse(null);
    }

    private void use(World world, Due d) {
        var activation = d.artefact.activation();
        if (activation.aimed()) {
            d.hero.getComponent(TransformComponent.class).ifPresent(t -> {
                var dir = new Vector2(d.aim).sub(t.pos.x, t.pos.y);
                if (!dir.isZero(1e-3f)) Combat.playAttack(d.hero, dir.nor());
            });
        }
        Log.info("Artefact", d.artefact.id());
        activation.action().use(new ArtefactAction.Use(world, hits, targets, d.hero, d.aim));
        d.hero.getOrAdd(ArtefactCooldownComponent.class, ArtefactCooldownComponent::new)
            .start(Combat.artefactCooldown(d.hero, activation.cooldown()));
    }

    private record Due(Entity hero, ItemDef artefact, Vector2 aim) {
    }
}
