package io.github.asdru22.fridium.text;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.I18NBundle;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.pets.PetDef;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.skills.Archetype;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.strings.Txt;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;

/**
 * The words the player reads, from the bundle {@link io.github.asdru22.fridium.Main} {@link #load}s. Client only: the
 * server sends ids, and the client names them here. Adding a language means adding a bundle file and a
 * {@link Language}.
 */
public final class Text {
    private static I18NBundle bundle;
    /**
     * The bundle's path without extension, kept so {@link #use} can read it again in another language.
     */
    private static FileHandle base;

    private Text() {
    }

    /**
     * Reads the English bundle at {@code base}, a path without the {@code .properties} extension. Call before any other
     * method.
     */
    public static void load(FileHandle base) {
        load(base, Language.ENGLISH);
    }

    /**
     * Reads the bundle at {@code base}, a path without the {@code .properties} extension, in {@code language}. Call
     * before any other method.
     */
    public static void load(FileHandle base, Language language) {
        Text.base = base;
        use(language);
    }

    /**
     * Reads the loaded bundle again in {@code language}: every string asked for from now on is in it.
     */
    public static void use(Language language) {
        bundle = I18NBundle.createBundle(base, language.locale());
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

    /**
     * Why a host turned this player away, by the key it sent. A host with keys this copy does not know is another version.
     */
    public static String refusal(String key) {
        try {
            return bundle.get(key);
        } catch (MissingResourceException e) {
            return get(Txt.REFUSED_VERSION);
        }
    }

    public static String item(ItemDef item) {
        return name("item", item.id());
    }

    /**
     * The lore of {@code item}, which must have some ({@link ItemDef#lore}), its lines split by {@code \n}.
     */
    public static String itemLore(ItemDef item) {
        return bundle.get("item." + item.id() + ".lore");
    }

    public static String effect(EffectDef effect) {
        return name("effect", effect.id());
    }

    /**
     * What {@code effect} does, as written, for {@link io.github.asdru22.fridium.ui.EffectText} to fill in.
     */
    public static String effectDescription(EffectDef effect) {
        return bundle.get("effect." + effect.id() + ".description");
    }

    public static String skill(SkillNode skill) {
        return name("skill", skill.id());
    }

    public static String archetype(Archetype archetype) {
        return name("archetype", archetype.id());
    }

    public static String ability(Ability ability) {
        return name("ability", ability.id());
    }

    public static String pet(PetDef pet) {
        return name("pet", pet.id());
    }

    /**
     * The name of {@code enemy}; only bosses have one.
     */
    public static String enemy(EnemyDef enemy) {
        return name("enemy", enemy.id());
    }

    public static String totem(TotemDef totem) {
        return name("totem", totem.id());
    }

    public static String npc(NpcDef npc) {
        return name("npc", npc.id());
    }

    public static String enchantment(EnchantmentDef enchantment) {
        return name("enchantment", enchantment.id());
    }

    public static String set(ArmorSetDef set) {
        return name("set", set.id());
    }

    public static String itemType(ItemType type) {
        return bundle.get(key("type", type));
    }

    public static String hero(HeroClass hero) {
        return bundle.get(key("hero", hero));
    }

    /**
     * How a hero plays, in a sentence or two, for the room's info window.
     */
    public static String heroDescription(HeroClass hero) {
        return bundle.get(key("hero", hero) + ".description");
    }

    /**
     * A stat's label, such as "Max health", for stat sheets and tooltips.
     */
    public static String stat(Stat stat) {
        return bundle.get(key("stat", stat));
    }

    /**
     * What a level reward brings, such as "Second artefact slot", for the level page.
     */
    public static String levelReward(LevelRewards.Reward reward) {
        return bundle.get(key("level.reward", reward));
    }

    /**
     * What going up from level {@code before} to {@code after} gives, a line each: the skill points, then the one-off
     * rewards.
     */
    public static List<String> levelGains(int before, int after) {
        int points = LevelRewards.skillPoints(after - before);
        var lines = new ArrayList<String>();
        lines.add(get(points == 1 ? Txt.LEVEL_POINTS_ONE : Txt.LEVEL_POINTS, Integer.toString(points)));
        for (var reward : LevelRewards.between(before, after)) lines.add(levelReward(reward));
        return lines;
    }

    /**
     * The bundle key of an enum constant: {@code Stat.MAX_HEALTH} under {@code stat} is {@code stat.max_health}.
     */
    private static String key(String prefix, Enum<?> constant) {
        return prefix + "." + constant.name().toLowerCase(Locale.ROOT);
    }

    private static String name(String kind, String id) {
        return bundle.get(kind + "." + id + ".name");
    }
}
