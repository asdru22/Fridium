package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.combat.AttackMirror;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ComboComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.ChargeStateComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.net.AttackAnswerComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent;
import io.github.asdru22.fridium.components.render.BeamLineComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Client side: asks {@link Controls} what the player does and sends it to the server as a {@link Protocol.Input}, every frame.
 * <ul>
 * <li>The move actions are relative to the screen, so the direction is rotated 45 degrees into the isometric f and g axes:
 * up on screen is +f +g, right on screen is +f -g, in the {@link IsoView}'s turned axes.</li>
 * <li>{@link Action#JUMP} jumps; the aim is the {@link AimComponent} target that {@link AimSystem} set on the client's own hero.</li>
 * <li>Combos are read here, into the hero's {@link ComboComponent}, so the HUD shows them at once: a press of
 * {@link Action#COMBO} (right click) starts one if an unlocked skill has a combo, and after {@link AbilitiesComponent#COMBO_LENGTH} clicks the combo is sent for the server to cast.
 * A combo is dropped after {@link #COMBO_WINDOW} seconds without a click. {@link Action#ATTACK} (left click) presses
 * inside a combo only count toward it; any other one is an attack.</li>
 * <li>{@link Action#ARTEFACTS} use the artefact worn in their slot, only while no window is open: inside one the same
 * keys may show item details or sell.</li>
 * <li>{@link Action#ATTACK} held on a door or a grave sends it every frame ({@link Protocol.Input#held}), for the
 * server to open the door or bring the grave's hero back once held long enough. Such a thing under the cursor blocks
 * attacks like a window does.</li>
 * </ul>
 * Each attack click sent also starts the {@link AttackMirror}'s cooldown, which the server's answer
 * ({@link AttackAnswerComponent}) then puts right. A click while the hero charges a Light Beam or holds an endless one
 * starts none: the server shoots that, or ends it, instead.
 * Each input sent is also queued on the hero's {@link PredictionComponent}, for
 * {@link io.github.asdru22.fridium.systems.net.PredictionSystem}. Add it after {@link AimSystem}.
 */
public final class ClientInputSystem implements GameSystem {
    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
    /**
     * Longest wait between two clicks of a combo, in seconds.
     */
    public static final float COMBO_WINDOW = 0.8f;

    private final GameClient client;
    private final Controls controls;
    /**
     * Whether the hero must stand still, as with the options open.
     */
    private final BooleanSupplier halted;
    /**
     * Whether a screen over the game, such as the skill tree, wants the mouse: clicks then neither attack nor start combos.
     */
    private final BooleanSupplier mouseTaken;
    /**
     * Whether a window over the game is open, such as the character window or the options.
     */
    private final BooleanSupplier windowOpen;
    private final AttackMirror attack;
    /**
     * The own player's skills as the server last reported them: without one that has a combo, no combo starts.
     */
    private final SkillsComponent skills;
    /**
     * Seconds between the own hero's attacks as it is equipped now, empty if it cannot attack.
     */
    /**
     * The own hero's stats, built from its synced skills and items: how long its attack cools down and the mana it takes.
     */
    private final Supplier<StatsComponent> stats;
    /**
     * Network id of the door or grave the button would hold now, under a cursor the game has, or -1.
     */
    private final IntSupplier held;
    /**
     * Which body of the player the inputs are for ({@link Protocol.Input#body}).
     */
    private final IntSupplier body;
    /**
     * Reused every frame: it is turned into bytes as it is sent.
     */
    private final Protocol.Input input = new Protocol.Input();
    private final Vector2 dir = new Vector2();
    private int seq;

    public ClientInputSystem(Controls controls, GameClient client, BooleanSupplier halted,
                             BooleanSupplier mouseTaken, BooleanSupplier windowOpen, IsoView view,
                             AttackMirror attack, Supplier<StatsComponent> stats,
                             SkillsComponent skills, IntSupplier held, IntSupplier body) {
        this.body = body;
        this.skills = skills;
        this.held = held;
        this.windowOpen = windowOpen;
        this.halted = halted;
        this.attack = attack;
        this.stats = stats;
        this.view = view;
        this.controls = controls;
        this.client = client;
        this.mouseTaken = mouseTaken;
    }

    /**
     * The artefact keys pressed this frame, as the mask {@link Protocol.Input#artefacts} carries.
     */
    private int artefactsPressed() {
        int mask = 0;
        for (int i = 0; i < Action.ARTEFACTS.size(); i++)
            if (controls.justPressed(Action.ARTEFACTS.get(i))) mask |= 1 << i;
        return mask;
    }

    private float axis(Action positive, Action negative) {
        return (controls.down(positive) ? 1 : 0) - (controls.down(negative) ? 1 : 0);
    }

    @Override
    public void update(World world, float delta) {
        boolean still = halted.getAsBoolean();
        float up = still ? 0 : axis(Action.MOVE_UP, Action.MOVE_DOWN);
        float right = still ? 0 : axis(Action.MOVE_RIGHT, Action.MOVE_LEFT);
        // Up and right on screen, in the view's f and g, then turned into the world's.
        view.dirFromView(up + right, up - right, dir).nor();
        input.moveF = dir.x;
        input.moveG = dir.y;
        input.body = body.getAsInt();
        input.seq = ++seq;
        input.jumps = !still && controls.justPressed(Action.JUMP) ? 1 : 0;
        input.attacks = 0;
        input.combo = null;
        input.artefacts = still || windowOpen.getAsBoolean() ? 0 : artefactsPressed();
        input.held = !still && controls.down(Action.ATTACK) ? held.getAsInt() : -1;
        attack.tick(delta);

        boolean free = !mouseTaken.getAsBoolean();
        boolean leftClick = free && controls.justPressed(Action.ATTACK);
        boolean rightClick = free && !leftClick && controls.justPressed(Action.COMBO);
        world.eachEntity(PlayerComponent.class, AimComponent.class, (e, p, aim) -> {
            // An answer to inputs this screen has not sent is none to it.
            e.getComponent(AttackAnswerComponent.class).filter(a -> a.applied <= seq)
                .ifPresent(a -> attack.answer(a.applied, a.started, a.wait));
            input.aimF = aim.target.x;
            input.aimG = aim.target.y;
            input.aimH = aim.target.z;
            boolean taken = e.getComponent(ComboComponent.class)
                .map(a -> combo(a, leftClick, rightClick, delta)).orElse(false);
            if (leftClick && !taken) {
                input.attacks = 1;
                var own = stats.get();
                // One that lets go of a charge is no attack. An attack the hero lacks the mana for is refused by the
                // server, so it starts no cooldown here either.
                if (!holdsLight(e) && Combat.canPayAttack(e, own)) {
                    // Timed effects may change how fast it attacks, and only the server's snapshots tell of them.
                    e.getComponent(EffectIconsComponent.class).ifPresent(icons -> icons.addTo(own));
                    Combat.cooldown(own).ifPresent(cooldown -> attack.click(cooldown, input.seq));
                }
            }
            e.getComponent(PredictionComponent.class).ifPresent(prediction -> {
                var pending = prediction.pending;
                pending.add(new PredictionComponent.PendingInput(input.seq, input.moveF, input.moveG, input.jumps > 0, delta));
                if (pending.size > PredictionComponent.MAX_PENDING) {
                    pending.removeIndex(0);
                    prediction.applied = Math.max(0, prediction.applied - 1);
                }
            });
        });
        client.send(input);
    }

    /**
     * Whether the hero charges a Light Beam or holds an endless one, so that the click is for that.
     */
    private static boolean holdsLight(Entity hero) {
        return hero.hasComponent(ChargeStateComponent.class) || hero.hasComponent(BeamLineComponent.class);
    }

    /**
     * Adds this frame's click to the combo in progress; returns whether a left click went into it.
     */
    private boolean combo(ComboComponent a, boolean left, boolean right, float delta) {
        a.idle += delta;
        a.messageShown = Math.max(0, a.messageShown - delta);
        if (a.idle > COMBO_WINDOW) a.combo.setLength(0);
        if (!left && !right) return false;
        // Only a right click starts a combo, so plain attacks never do, and only if there is an ability to cast.
        if (a.combo.isEmpty() && (!right || !skills.hasCombo())) return false;

        a.combo.append(left ? 'L' : 'R');
        a.idle = 0;
        if (a.combo.length() >= AbilitiesComponent.COMBO_LENGTH) {
            input.combo = a.combo.toString();
            a.combo.setLength(0);
        }
        return left;
    }
}
