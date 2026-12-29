package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Txt;

import java.util.function.Consumer;

/**
 * Client side: which NPC's window is open, as the server says ({@link Protocol.NpcVisit}): it opens and closes them, as
 * only it knows who is in reach. The player closes one at once ({@link #close}), which the server is told. What was last
 * refused in the window shows for {@link #REFUSAL_SECONDS}. One actor per {@link NpcWindow} shows it. Add it before
 * {@link StageSystem}.
 */
public final class NpcWindowSystem implements GameSystem {
    static final float REFUSAL_SECONDS = 2.5f;

    private final Consumer<Protocol.LeaveNpc> send;
    private final Consumer<SoundRef> speaker;
    /**
     * Who the window belongs to, or null while closed.
     */
    private NpcDef npc;
    private Txt refusal;
    private float refusalLeft;

    public NpcWindowSystem(Consumer<Protocol.LeaveNpc> send, Consumer<SoundRef> speaker) {
        this.send = send;
        this.speaker = speaker;
    }

    /**
     * The server opened or closed a window.
     */
    public void visit(Protocol.NpcVisit visit) {
        if (visit.npc == Protocol.NpcVisit.NONE) {
            shut();
            return;
        }
        npc = Npcs.get(visit.kind);
        refusal = null;
        speaker.accept(Sounds.UI_OPEN);
    }

    /**
     * The server refused something: said in the window, if one is open.
     */
    public void denied(Protocol.Denied denied) {
        if (npc == null) return;
        refusal = denied.reason;
        refusalLeft = REFUSAL_SECONDS;
    }

    public boolean isOpen() {
        return npc != null;
    }

    /**
     * Whether an NPC's window of this kind is open.
     */
    public boolean shows(NpcWindow window) {
        return npc != null && npc.window() == window;
    }

    /**
     * Who the window belongs to, or null while closed.
     */
    public NpcDef npc() {
        return npc;
    }

    /**
     * Why the server refused what the player last tried, for a while; else null.
     */
    public Txt refusal() {
        return refusal;
    }

    /**
     * Closes the window. False if it was closed already.
     */
    public boolean back() {
        if (npc == null) return false;
        close();
        return true;
    }

    /**
     * The player closes the window.
     */
    public void close() {
        if (npc == null) return;
        send.accept(new Protocol.LeaveNpc());
        shut();
    }

    private void shut() {
        if (npc != null) speaker.accept(Sounds.UI_CLOSE);
        npc = null;
        refusal = null;
    }

    @Override
    public void update(World world, float delta) {
        if (refusal != null && (refusalLeft -= delta) <= 0) refusal = null;
    }
}
