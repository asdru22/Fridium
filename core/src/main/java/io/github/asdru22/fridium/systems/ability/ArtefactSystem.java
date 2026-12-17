package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Cooldowns;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Server side: uses the artefact worn in each artefact slot whose key the hero's player pressed
 * ({@link PlayerInputComponent#artefacts}, one bit per {@link EquipSlot#ARTEFACTS} slot). Only an artefact with an
 * {@link ItemDef.Activation} does anything, and only once the slot's cooldown ({@link Cooldowns#artefact}) has run out
 * and its wearer pays the mana cost; the cooldown then starts at the artefact's less the wearer's
 * {@link io.github.asdru22.fridium.stats.Stat#COOLDOWN_REDUCTION} ({@link Combat#cooldown(Entity, float)}). Each
 * press of an active artefact is reported to the player like a cast: used, not ready or not enough mana. An aimed
 * artefact first turns its wearer toward the aim. {@link CooldownSystem} counts the cooldowns down. Add it after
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
        world.eachEntity(PlayerInputComponent.class, (e, in) -> {
            int pressed = in.artefacts;
            in.artefacts = 0;
            if (pressed == 0 || !Combat.alive(e)) return;
            for (var slot : EquipSlot.ARTEFACTS) {
                int n = slot.artefactSlot();
                if ((pressed & 1 << n - 1) != 0) press(e, in, slot, n);
            }
        });
        if (due.isEmpty()) return;
        targets.refresh(world);
        for (var d : due) use(world, d);
        due.clear();
    }

    private void press(Entity hero, PlayerInputComponent in, EquipSlot slot, int n) {
        activeArtefact(hero, slot).ifPresent(artefact -> press(hero, in, artefact, Cooldowns.artefact(n)));
    }

    private void press(Entity hero, PlayerInputComponent in, ItemDef artefact, String id) {
        boolean ready = hero.getComponent(CooldownsComponent.class).map(c -> c.cooldowns.ready(id)).orElse(true);
        if (!ready) {
            in.report(artefact.id(), true, Outcome.ON_COOLDOWN);
            return;
        }
        double cost = artefact.activation().manaCost();
        if (cost > 0 && !hero.getComponent(ManaComponent.class).map(m -> m.spend(cost)).orElse(false)) {
            in.report(artefact.id(), true, Outcome.NO_MANA);
            return;
        }
        due.add(new Due(hero, artefact, id, new Vector2(in.aim)));
    }

    /**
     * The artefact {@code hero} wears in {@code slot} if it can be used; empty if it wears none or a passive one.
     */
    private static Optional<ItemDef> activeArtefact(Entity hero, EquipSlot slot) {
        return hero.getComponent(InventoryComponent.class)
            .flatMap(inventory -> inventory.equipped(slot))
            .map(ItemInstance::def)
            .filter(def -> def.activation() != null);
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
        d.hero.getOrAdd(CooldownsComponent.class, CooldownsComponent::new).cooldowns
            .start(d.cooldown, Combat.cooldown(d.hero, activation.cooldown()));
        d.hero.getComponent(PlayerInputComponent.class)
            .ifPresent(in -> in.report(d.artefact.id(), true, Outcome.CAST));
    }

    private record Due(Entity hero, ItemDef artefact, String cooldown, Vector2 aim) {
    }
}
