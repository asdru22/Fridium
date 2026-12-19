package io.github.asdru22.fridium.text;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.I18NBundle;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.pets.PetDef;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Locale;

/**
 * The words the player reads, from the bundle {@link io.github.asdru22.fridium.Main} {@link #load}s. Client only: the
 * server sends ids, and the client names them here. Adding a language means adding a bundle file.
 */
public final class Text {
    private static I18NBundle bundle;

    private Text() {
    }

    /**
     * Reads the bundle at {@code base}, a path without the {@code .properties} extension. Call before any other method.
     */
    public static void load(FileHandle base) {
        bundle = I18NBundle.createBundle(base, Locale.ROOT);
    }

    /**
     * The string {@code txt}, with {@code args} in place of its {@code {0}}, {@code {1}}, and so on.
     */
    public static String get(Txt txt, Object... args) {
        return bundle.format(txt.key(), args);
    }

    /**
     * The text under {@code key} as written, placeholders and all, for
     * {@link io.github.asdru22.fridium.ui.Descriptions} to fill in.
     */
    public static String template(String key) {
        return bundle.get(key);
    }

    public static String item(ItemDef item) {
        return name("item", item.id());
    }

    public static String effect(EffectDef effect) {
        return name("effect", effect.id());
    }

    /**
     * What {@code effect} does, in words, for the character window's tooltip.
     */
    public static String effectDescription(EffectDef effect) {
        return bundle.get("effect." + effect.id() + ".description");
    }

    public static String skill(SkillNode skill) {
        return name("skill", skill.id());
    }

    public static String ability(Ability ability) {
        return name("ability", ability.id());
    }

    public static String pet(PetDef pet) {
        return name("pet", pet.id());
    }

    public static String totem(TotemDef totem) {
        return name("totem", totem.id());
    }

    public static String enchantment(EnchantmentDef enchantment) {
        return name("enchantment", enchantment.id());
    }

    public static String set(ArmorSetDef set) {
        return name("set", set.id());
    }

    public static String itemType(ItemType type) {
        return bundle.get("type." + type.name().toLowerCase(Locale.ROOT));
    }

    public static String hero(HeroClass hero) {
        return bundle.get("hero." + hero.name().toLowerCase(Locale.ROOT));
    }

    /**
     * A stat's label, such as "Max health", for stat sheets and tooltips.
     */
    public static String stat(Stat stat) {
        return bundle.get("stat." + stat.name().toLowerCase(Locale.ROOT));
    }

    /**
     * What a level reward brings, such as "Second artefact slot", for the level page.
     */
    public static String levelReward(LevelRewards.Reward reward) {
        return bundle.get("level.reward." + reward.name().toLowerCase(Locale.ROOT));
    }

    private static String name(String kind, String id) {
        return bundle.get(kind + "." + id + ".name");
    }
}
