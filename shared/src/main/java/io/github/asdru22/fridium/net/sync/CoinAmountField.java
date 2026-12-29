package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.inventory.CoinAmountComponent;
import io.github.asdru22.fridium.components.inventory.CoinComponent;
import io.github.asdru22.fridium.components.render.HoverTargetComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

/**
 * How many coins a pile is worth: {@link CoinComponent#amount} into the replica's {@link CoinAmountComponent}, and its
 * hover name, which says it.
 */
final class CoinAmountField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(CoinComponent.class).ifPresent(coins -> s.amount = coins.amount);
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        var coins = e.getComponent(CoinAmountComponent.class).orElse(null);
        if (coins == null || coins.amount == b.amount) return;
        coins.amount = b.amount;
        // No reach: coins are taken by walking over them, so the name is all there is.
        e.addComponent(HoverTargetComponent.class, new HoverTargetComponent(null))
            .addComponent(ItemLabelComponent.class, new ItemLabelComponent(Text.get(Txt.COIN_LABEL, b.amount)));
    }
}
