package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Input.Buttons;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.client.ScriptedRawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.combat.AttackMirror;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ComboComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.ChargeStateComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Connector;
import io.github.asdru22.fridium.net.Link;
import io.github.asdru22.fridium.net.LinkListener;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.sync.StateFields;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.ChargeSystem;
import io.github.asdru22.fridium.systems.ability.HeldLightSystem;
import io.github.asdru22.fridium.systems.combat.ShootInputSystem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A Charged Shot played by a client whose clicks take {@link #LAG} ticks to the server, and the answers as many back.
 */
class ChargeOverDelayTest {
    /**
     * 100 ms each way.
     */
    private static final int LAG = 6;
    private static final int SIZE = 10;

    private final ScriptedRawInput raw = new ScriptedRawInput();
    private final AttackMirror mirror = new AttackMirror();
    private final List<Protocol.Input> sent = new ArrayList<>();
    private final List<Protocol.EntityState> states = new ArrayList<>();
    private final World server = new World(), screen = new World();
    private final StatsComponent stats = new StatsComponent().with(Stat.ATTACK_SPEED, 1)
        .with(Stat.PROJECTILE_SPEED, 10).with(Stat.RANGE, 7).with(Stat.MOVE_SPEED, 4);
    private GameClient client;
    private Entity hero, own;
    /**
     * What the hero shot so far, by the look of it.
     */
    private final List<ProjectileStyle> shots = new ArrayList<>();
    private final Set<Entity> known = new HashSet<>();

    @BeforeEach
    void connect() throws IOException {
        client = new GameClient(new Connector() {
            @Override
            public Link connect(LinkListener listener) {
                return new Link() {
                    @Override
                    public void send(Object message) {
                        if (message instanceof Protocol.Input in) sent.add(copy(in));
                    }

                    @Override
                    public void close() {
                    }
                };
            }

            @Override
            public float interpolationDelay() {
                return 0;
            }
        });
        client.connect();
        var skills = new SkillsComponent(SkillTrees.of(HeroClass.ARCHER), 0);
        skills.sync(0, new String[]{ArcherSkills.ARROW_RAIN.id()});
        screen.addSystem(new ClientInputSystem(new Controls(new Settings(), raw), client, () -> false, () -> false,
            () -> false, new IsoView(0, 0), mirror, () -> stats, skills, () -> -1, () -> 0));
        own = screen.spawn().addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(ComboComponent.class, new ComboComponent());

        var level = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++) for (int g = 0; g < SIZE; g++) level.column(f, g, Blocks.stack(Blocks.GRASS));
        server.addSystem(new PlayerInputSystem(level.build())).addSystem(new ChargeSystem(CombatRecord.NONE))
            .addSystem(new HeldLightSystem())
            .addSystem(new ShootInputSystem(new HitResolver(new SplittableRandom(1))));
        var abilities = new AbilitiesComponent();
        abilities.bind("RLL", Abilities.CHARGED_SHOT);
        hero = server.spawn().addComponent(TransformComponent.class, new TransformComponent(5, 5, Level.FLOOR_H))
            .addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(StatsComponent.class, stats)
            .addComponent(ManaComponent.class, new ManaComponent(100))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(AbilitiesComponent.class, abilities)
            .addComponent(RangedAttackComponent.class, new RangedAttackComponent(TestItems.BOW));
    }

    @AfterEach
    void leave() {
        client.dispose();
    }

    private static Protocol.Input copy(Protocol.Input in) {
        var copy = new Protocol.Input();
        copy.seq = in.seq;
        copy.attacks = in.attacks;
        copy.combo = in.combo;
        copy.held = in.held;
        return copy;
    }

    /**
     * One frame of the client and one tick of the server, each hearing what the other said {@link #LAG} ticks ago.
     */
    private void tick() {
        if (states.size() > LAG) {
            var heard = states.get(states.size() - 1 - LAG);
            for (var field : StateFields.ALL) field.read(own, heard, heard, 1);
        }
        screen.update(Network.TICK);
        raw.nextFrame();
        if (sent.size() > LAG) hero.getComponent(PlayerInputComponent.class).orElseThrow()
            .add(sent.get(sent.size() - 1 - LAG));
        server.update(Network.TICK);
        server.eachEntity(ProjectileComponent.class, (e, shot) -> {
            if (known.add(e)) shots.add(shot.type.style());
        });
        var state = new Protocol.EntityState();
        state.inputSeq = hero.getComponent(PlayerInputComponent.class).orElseThrow().seq;
        for (var field : StateFields.ALL) field.write(hero, state);
        states.add(state);
    }

    private void pass(int ticks) {
        for (int i = 0; i < ticks; i++) tick();
    }

    private void click(int button) {
        raw.pressButton(button);
        tick();
        raw.releaseButton(button);
    }

    private void cast() {
        click(Buttons.RIGHT);
        click(Buttons.LEFT);
        click(Buttons.LEFT);
    }

    @Test
    void theClickThatLetsGoOfTheChargeIsNoAttackOnEitherSide() {
        cast();
        assertTrue(shots.isEmpty(), "casting shoots nothing");
        pass(2 * LAG + 60);
        assertTrue(own.hasComponent(ChargeStateComponent.class), "the player sees the charge");
        click(Buttons.LEFT);
        assertEquals(1, mirror.readiness(), "nothing cools down for it");
        pass(LAG);
        assertEquals(List.of(ProjectileStyle.LIGHT_BEAM), shots);
        // One more, as a client hears of a tick at the start of a later frame.
        pass(LAG + 1);
        assertFalse(own.hasComponent(ChargeStateComponent.class));
        assertEquals(1, mirror.readiness());
    }

    /**
     * The player sees the charge begin a moment late: a click before that still lets go of it, and the bar it wrongly
     * started is put right by the answer.
     */
    @Test
    void aClickBeforeTheChargeIsSeenIsPutRight() {
        cast();
        pass(3);
        click(Buttons.LEFT);
        pass(2 * LAG + 1);
        assertEquals(List.of(ProjectileStyle.LIGHT_BEAM), shots);
        assertEquals(1, mirror.readiness());
    }

    /**
     * And sees it end as late: a click before that is an attack, whose cooldown shows once the answer is there.
     */
    @Test
    void aClickBeforeTheEndIsSeenIsAnAttack() {
        cast();
        pass(2 * LAG + 60);
        click(Buttons.LEFT);
        pass(3);
        click(Buttons.LEFT);
        pass(LAG);
        assertEquals(List.of(ProjectileStyle.LIGHT_BEAM, ProjectileStyle.ARROW), shots);
        pass(LAG + 1);
        assertTrue(mirror.readiness() < 1, "the attack cools down");
    }
}
