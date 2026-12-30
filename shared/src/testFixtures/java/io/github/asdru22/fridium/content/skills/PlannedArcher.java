package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.skills.PlannedTree.Row;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.List;
import java.util.Map;

/**
 * The archer tree as {@code docs/design/archer.md} plans it, for {@link ArchetypeRules} to check, and to compare the one in
 * {@link ArcherSkills} with.
 */
final class PlannedArcher {
    static final Archetype TRAPPER = new Archetype("trapper", Archetype.Role.DAMAGE);
    static final Archetype SKIRMISHER = new Archetype("skirmisher", Archetype.Role.DAMAGE);
    static final Archetype DEADEYE = new Archetype("deadeye", Archetype.Role.DAMAGE);

    private static final PlannedTree PLANNED = new PlannedTree(HeroClass.ARCHER, Map.of("arrow-rain", "RRL",
        "powder-keg", "RLR", "grappling-hook", "RRR", "light-beam", "RLL"), List.of(
        new Row("arrow-rain", SkillKind.ABILITY, null, 4, 0, null, null),
        new Row("light-feet", SkillKind.STAT, null, 4, 1, "arrow-rain", null),
        new Row("powder-keg", SkillKind.ABILITY, null, 3, 2, "light-feet", null),
        new Row("deep-focus", SkillKind.STAT, null, 4, 3, "light-feet", null),
        new Row("grappling-hook", SkillKind.ABILITY, null, 3, 4, "deep-focus", null),
        new Row("keen-eye", SkillKind.STAT, null, 4, 5, "deep-focus", null),
        new Row("light-beam", SkillKind.ABILITY, null, 3, 6, "keen-eye", null),
        new Row("preparation", SkillKind.STAT, TRAPPER, 1, 1, "arrow-rain", null),
        new Row("big-barrel", SkillKind.UPGRADE, TRAPPER, 1, 2, "preparation", "powder-keg"),
        new Row("long-throw", SkillKind.UPGRADE, TRAPPER, 0, 3, "big-barrel", "powder-keg"),
        new Row("thorny-ground", SkillKind.UPGRADE, TRAPPER, 2, 3, "big-barrel", "arrow-rain"),
        new Row("black-powder", SkillKind.POWER, TRAPPER, 1, 4, "big-barrel", "powder-keg"),
        new Row("ambush", SkillKind.UPGRADE, TRAPPER, 0, 5, "black-powder", "grappling-hook"),
        new Row("minefield", SkillKind.CHANGE, TRAPPER, 1, 5, "black-powder", "powder-keg"),
        new Row("blinding-light", SkillKind.UPGRADE, TRAPPER, 2, 6, "black-powder", "light-beam"),
        new Row("chain-reaction", SkillKind.MILESTONE, TRAPPER, 1, 7, "minefield", "powder-keg"),
        new Row("salvage", SkillKind.VERSION, TRAPPER, 1, 9, "chain-reaction", "powder-keg"),
        new Row("storm-craft", SkillKind.STAT, TRAPPER, 1, 10, "salvage", null),
        new Row("scorched-earth", SkillKind.VERSION, TRAPPER, 1, 11, "storm-craft", "powder-keg"),
        new Row("big-bang", SkillKind.FINAL_FORM, TRAPPER, 1, 13, "scorched-earth", "powder-keg"),
        new Row("quick-fingers", SkillKind.STAT, SKIRMISHER, 6, 2, "light-feet", null),
        new Row("nail-bomb", SkillKind.UPGRADE, SKIRMISHER, 5, 3, "quick-fingers", "powder-keg"),
        new Row("full-quiver", SkillKind.UPGRADE, SKIRMISHER, 6, 3, "quick-fingers", "arrow-rain"),
        new Row("sharp-rain", SkillKind.POWER, SKIRMISHER, 6, 4, "full-quiver", "arrow-rain"),
        new Row("parting-shots", SkillKind.UPGRADE, SKIRMISHER, 5, 5, "sharp-rain", "grappling-hook"),
        new Row("rain-shots", SkillKind.CHANGE, SKIRMISHER, 6, 5, "sharp-rain", "arrow-rain"),
        new Row("pincushion", SkillKind.MILESTONE, SKIRMISHER, 6, 7, "rain-shots", "arrow-rain"),
        new Row("quick-reload", SkillKind.UPGRADE, SKIRMISHER, 4, 8, "sharp-rain", "light-beam"),
        new Row("retrieval", SkillKind.VERSION, SKIRMISHER, 6, 8, "pincushion", "arrow-rain"),
        new Row("shrapnel", SkillKind.VERSION, SKIRMISHER, 5, 9, "retrieval", "arrow-rain"),
        new Row("barbed-tips", SkillKind.STAT, SKIRMISHER, 6, 10, "retrieval", null),
        new Row("endless-rain", SkillKind.VERSION, SKIRMISHER, 6, 11, "barbed-tips", "arrow-rain"),
        new Row("recall", SkillKind.FINAL_FORM, SKIRMISHER, 4, 13, "endless-rain", "arrow-rain"),
        new Row("steady-hand", SkillKind.STAT, DEADEYE, 8, 1, "light-feet", null),
        new Row("deep-impact", SkillKind.UPGRADE, DEADEYE, 7, 3, "steady-hand", "arrow-rain"),
        new Row("long-shot", SkillKind.UPGRADE, DEADEYE, 9, 3, "steady-hand", "powder-keg"),
        new Row("heavy-arrow", SkillKind.CHANGE, DEADEYE, 7, 5, "steady-hand", "arrow-rain"),
        new Row("high-ground", SkillKind.UPGRADE, DEADEYE, 9, 5, "steady-hand", "grappling-hook"),
        new Row("long-sight", SkillKind.UPGRADE, DEADEYE, 8, 6, "steady-hand", "light-beam"),
        new Row("beam-power", SkillKind.POWER, DEADEYE, 8, 7, "long-sight", "light-beam"),
        new Row("charged-shot", SkillKind.CHANGE, DEADEYE, 8, 8, "beam-power", "light-beam"),
        new Row("overcharge", SkillKind.MILESTONE, DEADEYE, 8, 9, "charged-shot", "light-beam"),
        new Row("sure-footing", SkillKind.VERSION, DEADEYE, 8, 10, "overcharge", "light-beam"),
        new Row("deep-breath", SkillKind.STAT, DEADEYE, 8, 11, "sure-footing", null),
        new Row("burn-through", SkillKind.VERSION, DEADEYE, 8, 12, "deep-breath", "light-beam"),
        new Row("eternal-light", SkillKind.FINAL_FORM, DEADEYE, 8, 13, "burn-through", "light-beam")));

    static SkillTree tree() {
        return PLANNED.tree();
    }

    private PlannedArcher() {
    }
}
