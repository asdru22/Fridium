package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.net.Protocol;

import java.util.function.Consumer;

/**
 * Client side: whether the player has the Druid whose window is open reset their skill tree: asked twice, as it undoes
 * every choice. The skills are those of the {@link SkillsComponent}. Nothing changes here: {@link #press} only asks.
 * {@link ResetWindow} shows it.
 */
public final class ResetChoice {
    private final SkillsComponent skills;
    private final Consumer<Protocol.ResetSkills> send;
    private int druid = Protocol.NpcVisit.NONE;
    /**
     * Whether the player pressed once, and the next press does it.
     */
    private boolean sure;
    /**
     * Whether it was asked for and not answered yet: a double click must not ask twice.
     */
    private boolean asked;

    public ResetChoice(SkillsComponent skills, Consumer<Protocol.ResetSkills> send) {
        this.skills = skills;
        this.send = send;
    }

    /**
     * The window of the NPC with network id {@code npc} opened, or closed: nothing is pressed in it.
     */
    public void visit(int npc) {
        druid = npc;
        skillsChanged();
    }

    /**
     * The server reported the skills again: what was pressed was about others.
     */
    public void skillsChanged() {
        sure = false;
        asked = false;
    }

    /**
     * Skill points a reset gives back; 0 without any skill to forget.
     */
    public int points() {
        return skills.spent();
    }

    /**
     * Whether there is something to forget that was not asked for yet.
     */
    public boolean canPress() {
        return points() > 0 && !asked;
    }

    /**
     * Whether the next {@link #press} does it.
     */
    public boolean sure() {
        return sure;
    }

    /**
     * The first press only makes {@link #sure}; the second asks the server to reset the skills.
     */
    public void press() {
        if (!canPress()) return;
        if (!sure) {
            sure = true;
            return;
        }
        sure = false;
        asked = true;
        var message = new Protocol.ResetSkills();
        message.npc = druid;
        send.accept(message);
    }
}
