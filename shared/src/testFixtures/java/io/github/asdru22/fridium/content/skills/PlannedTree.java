package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * The shape of a tree as a plan's table has it, with any ability standing in for the ones it will cast, so that
 * {@link ArchetypeRules} can check it before it is built.
 *
 * @param combos the combo of each ability, by the id of its row
 * @param rows   parents and abilities before what names them
 */
record PlannedTree(HeroClass hero, Map<String, String> combos, List<Row> rows) {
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

    SkillTree tree() {
        return tree(UnaryOperator.identity());
    }

    /**
     * The tree with each row put through {@code edit}.
     */
    SkillTree tree(UnaryOperator<Row> edit) {
        var nodes = new LinkedHashMap<String, SkillNode>();
        for (var planned : rows) {
            var row = edit.apply(planned);
            var builder = SkillNode.builder(row.id(), row.kind()).in(row.archetype()).at(row.col(), row.row());
            if (row.below() != null) builder.below(nodes.get(row.below()));
            Ability ability = row.kind() == SkillKind.CHANGE ? Abilities.LIGHT_BEAM : Abilities.DASH;
            if (row.kind() == SkillKind.ABILITY) builder.casts(combos.get(row.id()), ability);
            else if (row.kind() == SkillKind.CHANGE) builder.changes(nodes.get(row.touches()), ability);
            else if (row.touches() != null) builder.touches(nodes.get(row.touches()));
            nodes.put(row.id(), builder.build());
        }
        return SkillTree.build(hero, nodes.values().toArray(SkillNode[]::new));
    }
}
