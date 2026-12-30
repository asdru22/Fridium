package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.BeamUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Each hit of its holder's weapon takes the share {@code cheaper} (0.1 for 10%) off the price of the next Light Beam, for
 * {@code most} hits at most, and casting one starts over. The hits are counted in the power of
 * {@link Effects#QUICK_RELOAD}, lost {@link #SECONDS} after the last. None count while time stands still
 * ({@link TimeStop}), or a hero could leave the lobby with them.
 */
public record QuickReload(double cheaper, int most) implements Perk, BeamUpgrade {
    private static final float SECONDS = 10;
    private static final SavedUp COUNTED = new SavedUp(Effects.QUICK_RELOAD);

    @Override
    public void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
        if (landed.weapon() && !TimeStop.stopped(self)) COUNTED.set(self, Math.min(most, COUNTED.of(self) + 1), SECONDS);
    }

    @Override
    public double price(Entity self, double price) {
        return price * (1 - cheaper * COUNTED.of(self));
    }

    @Override
    public void cast(Entity self) {
        COUNTED.clear(self);
    }

    @Override
    public void takenOff(Entity self) {
        COUNTED.clear(self);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("cheaper", cheaper * 100, "most", cheaper * most * 100);
    }
}
