package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * The paladin tree of {@code docs/plan.md}, not built yet: its shape, with any ability standing in for the ones it will
 * cast. It gives {@link ArchetypeRules} a tree to pass, and one to break a node of at a time.
 */
final class PlannedPaladin {
    static final Archetype VANGUARD = new Archetype("vanguard", Archetype.Role.DAMAGE);
    static final Archetype WARDEN = new Archetype("warden", Archetype.Role.SUPPORT);
    static final Archetype BULWARK = new Archetype("bulwark", Archetype.Role.TANK);

    /**
     * One node: {@code below} names its parent (null for the root) and {@code touches} its ability (null for none).
     */
    record Row(String id, SkillKind kind, Archetype archetype, int col, int row, String below, String touches) {
        Row at(int col, int row) {
            return new Row(id, kind, archetype, col, row, below, touches);
        }

        Row below(String parent) {
            return new Row(id, kind, archetype, col, row, parent, touches);
        }

        Row touching(String ability) {
            return new Row(id, kind, archetype, col, row, below, ability);
        }
    }

    private static final Map<String, String> COMBOS = Map.of("dash", "RRR", "totem", "RRL", "brace", "RLR",
        "judgement", "RLL");

    private static final List<Row> ROWS = List.of(
        new Row("dash", SkillKind.ABILITY, null, 4, 0, null, null),
        new Row("toughness", SkillKind.STAT, null, 4, 1, "dash", null),
        new Row("totem", SkillKind.ABILITY, null, 3, 2, "toughness", null),
        new Row("reserves", SkillKind.STAT, null, 4, 5, "toughness", null),
        new Row("brace", SkillKind.ABILITY, null, 3, 6, "reserves", null),
        new Row("drill", SkillKind.STAT, null, 4, 8, "reserves", null),
        new Row("judgement", SkillKind.ABILITY, null, 3, 9, "drill", null),
        new Row("sharp-edge", SkillKind.STAT, VANGUARD, 1, 1, "dash", null),
        new Row("light-step", SkillKind.UPGRADE, VANGUARD, 1, 2, "sharp-edge", "dash"),
        new Row("momentum", SkillKind.POWER, VANGUARD, 1, 3, "light-step", "dash"),
        new Row("dome-rush", SkillKind.UPGRADE, VANGUARD, 2, 3, "light-step", "totem"),
        new Row("intercept", SkillKind.CHANGE, VANGUARD, 1, 4, "momentum", "dash"),
        new Row("bodyguard", SkillKind.VERSION, VANGUARD, 2, 5, "intercept", "dash"),
        new Row("chain-intercept", SkillKind.MILESTONE, VANGUARD, 1, 6, "intercept", "dash"),
        new Row("riposte", SkillKind.UPGRADE, VANGUARD, 0, 7, "momentum", "brace"),
        new Row("avenger", SkillKind.VERSION, VANGUARD, 1, 8, "chain-intercept", "dash"),
        new Row("execute", SkillKind.UPGRADE, VANGUARD, 2, 10, "avenger", "judgement"),
        new Row("fallen-star", SkillKind.FINAL_FORM, VANGUARD, 1, 11, "avenger", "dash"),
        new Row("devotion", SkillKind.STAT, WARDEN, 6, 2, "toughness", null),
        new Row("lasting-totem", SkillKind.UPGRADE, WARDEN, 6, 3, "devotion", "totem"),
        new Row("sturdy-totem", SkillKind.UPGRADE, WARDEN, 5, 4, "lasting-totem", "totem"),
        new Row("totem-power", SkillKind.POWER, WARDEN, 6, 4, "lasting-totem", "totem"),
        new Row("mending-totem", SkillKind.CHANGE, WARDEN, 6, 5, "totem-power", "totem"),
        new Row("twin-domes", SkillKind.MILESTONE, WARDEN, 6, 6, "mending-totem", "totem"),
        new Row("overflow", SkillKind.VERSION, WARDEN, 6, 7, "twin-domes", "totem"),
        new Row("shared-vigil", SkillKind.UPGRADE, WARDEN, 5, 7, "sturdy-totem", "brace"),
        new Row("last-light", SkillKind.VERSION, WARDEN, 5, 9, "overflow", "totem"),
        new Row("passing-judgement", SkillKind.UPGRADE, WARDEN, 3, 10, "sturdy-totem", "judgement"),
        new Row("sanctuary", SkillKind.FINAL_FORM, WARDEN, 4, 11, "overflow", "totem"),
        new Row("plating", SkillKind.STAT, BULWARK, 8, 1, "toughness", null),
        new Row("quick-planting", SkillKind.UPGRADE, BULWARK, 9, 3, "plating", "totem"),
        new Row("taunt-totem", SkillKind.CHANGE, BULWARK, 7, 5, "plating", "totem"),
        new Row("spite", SkillKind.VERSION, BULWARK, 7, 6, "taunt-totem", "totem"),
        new Row("long-stand", SkillKind.UPGRADE, BULWARK, 8, 6, "plating", "brace"),
        new Row("iron-will", SkillKind.POWER, BULWARK, 8, 7, "long-stand", "brace"),
        new Row("guard", SkillKind.CHANGE, BULWARK, 8, 8, "iron-will", "brace"),
        new Row("challenge", SkillKind.MILESTONE, BULWARK, 8, 9, "guard", "brace"),
        new Row("shaken-faith", SkillKind.UPGRADE, BULWARK, 9, 10, "iron-will", "judgement"),
        new Row("spiked-shield", SkillKind.VERSION, BULWARK, 8, 10, "challenge", "brace"),
        new Row("bastion", SkillKind.FINAL_FORM, BULWARK, 8, 11, "spiked-shield", "brace"));

    static SkillTree tree() {
        return tree(UnaryOperator.identity());
    }

    /**
     * The tree with each row put through {@code edit}.
     */
    static SkillTree tree(UnaryOperator<Row> edit) {
        var nodes = new LinkedHashMap<String, SkillNode>();
        for (var planned : ROWS) {
            var row = edit.apply(planned);
            var builder = SkillNode.builder(row.id(), row.kind()).in(row.archetype()).at(row.col(), row.row());
            if (row.below() != null) builder.below(nodes.get(row.below()));
            Ability ability = row.kind() == SkillKind.CHANGE ? Abilities.LIGHT_BEAM : Abilities.DASH;
            if (row.kind() == SkillKind.ABILITY) builder.casts(COMBOS.get(row.id()), ability);
            else if (row.kind() == SkillKind.CHANGE) builder.changes(nodes.get(row.touches()), ability);
            else if (row.touches() != null) builder.touches(nodes.get(row.touches()));
            nodes.put(row.id(), builder.build());
        }
        return SkillTree.build(HeroClass.PALADIN, nodes.values().toArray(SkillNode[]::new));
    }

    private PlannedPaladin() {
    }
}
