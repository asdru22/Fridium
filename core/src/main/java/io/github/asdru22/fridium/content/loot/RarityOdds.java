package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.random.Weighted;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * How often items of each rarity are found, as weights relative to each other; 0 for one never found. How many items
 * share a rarity does not matter: first the rarity is picked, then one of its items, each as likely.
 */
public record RarityOdds(int common, int rare, int epic, int legendary, int mythic) {
    /**
     * Of mobs, chests and merchants.
     */
    public static final RarityOdds ORDINARY = new RarityOdds(50, 33, 14, 3, 0);
    /**
     * Of a boss's chest.
     */
    public static final RarityOdds PRIZE = new RarityOdds(35, 30, 22, 13, 0);

    /**
     * The weight of each rarity, by its ordinal.
     */
    private List<Integer> weights() {
        return List.of(common, rare, epic, legendary, mythic);
    }

    /**
     * Whether an item of {@code rarity} is ever found at {@code place}.
     */
    public boolean gives(Rarity rarity, LootPlace place) {
        return weights().get(rarity.ordinal()) > 0 && place.allows(rarity);
    }

    /**
     * One of {@code items} as found at {@code place}, by the weights of the rarities there are among them; empty if none
     * of them can be found there. Each point of {@code luck} raises a rarity's weight by how far it is above common.
     */
    public Optional<ItemDef> pick(Collection<ItemDef> items, LootPlace place, double luck, SplittableRandom rng) {
        var found = items.stream().filter(item -> gives(item.rarity(), place)).toList();
        if (found.isEmpty()) return Optional.empty();
        var rarities = found.stream().map(ItemDef::rarity).distinct().sorted().toList();
        var weights = weights();
        var rarity = new Weighted<>(rarities, r -> weights.get(r.ordinal()), Rarity::ordinal).pick(rng, luck);
        var such = found.stream().filter(item -> item.rarity() == rarity).toList();
        return Optional.of(such.get(rng.nextInt(such.size())));
    }
}
