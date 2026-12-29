package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.content.skills.Shut;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

import java.util.stream.Collectors;

/**
 * Client side: the skill tree's wording of a {@link Shut}, such as "Needs: Dash" or "4 of 7 Warden skills".
 */
final class ShutText {
    private ShutText() {
    }

    static String of(Shut shut) {
        return switch (shut) {
            case Shut.Rival(var rival) -> Text.get(Txt.SKILLS_LOCKED_BY, Text.skill(rival));
            case Shut.Needs(var missing, var anyOne) -> Text.get(anyOne ? Txt.SKILLS_NEEDS_ANY : Txt.SKILLS_NEEDS,
                missing.stream().map(Text::skill).collect(Collectors.joining(", ")));
            case Shut.Ability(SkillNode ability) -> Text.get(Txt.SKILLS_NEEDS, Text.skill(ability));
            case Shut.Gate(var archetype, var owned, var needed) ->
                Text.get(Txt.SKILLS_GATE, owned, needed, Text.archetype(archetype));
            case Shut.Points ignored -> Text.get(Txt.SKILLS_NOT_ENOUGH);
        };
    }
}
