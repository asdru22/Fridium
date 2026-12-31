package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.perks.QuickReload;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.skills.SkillKind;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.start.HeroPreset;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.server.start.Presets;
import io.github.asdru22.fridium.server.start.SkillPick;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link HeroSheet#resetSkills} for the pure build of every archetype, which has all kinds of skill.
 */
class ResetSkillsTest {
    private static final List<String> COMBOS = List.of("RRR", "RRL", "RLR", "RLL");
    /**
     * What an orc's hit or a heal leaves on whoever takes it, whatever that one's skills are.
     */
    private static final Set<String> OF_A_HIT = Set.of("HitsTakenComponent", "HealsTakenComponent",
        "InvulnerableComponent", "KnockbackComponent");
    private static final Set<String> A_FLASH = Set.of("AreaComponent", "AreaFlashComponent", "NetIdComponent",
        "NetKindComponent", "TransformComponent");

    /**
     * A start with one pure build, and the other build of the same class its hero turns to.
     */
    private record Build(String name, HeroStart start, HeroStart other) {
        static Build of(String name, HeroClass hero, HeroPreset preset, HeroPreset other) {
            return new Build(name, preset.startFor(hero), other.startFor(hero));
        }

        /**
         * The same hero with all of its points left to spend.
         */
        HeroStart unspent() {
            return new HeroStart(start.hero(), start.level(), start.xp(), start.coins(), SkillPick.NONE, points(),
                start.worn(), start.bag());
        }

        int points() {
            var skills = start.newSkills();
            return skills.points() + skills.spent();
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static Stream<Build> builds() {
        return Stream.of(Build.of("vanguard", HeroClass.PALADIN, Presets.VANGUARD, Presets.WARDEN),
            Build.of("warden", HeroClass.PALADIN, Presets.WARDEN, Presets.BULWARK),
            Build.of("bulwark", HeroClass.PALADIN, Presets.BULWARK, Presets.VANGUARD),
            Build.of("trapper", HeroClass.ARCHER, Presets.TRAPPER, Presets.SKIRMISHER),
            Build.of("skirmisher", HeroClass.ARCHER, Presets.SKIRMISHER, Presets.DEADEYE),
            Build.of("deadeye", HeroClass.ARCHER, Presets.DEADEYE, Presets.TRAPPER));
    }

    /**
     * The component types {@code e} has, by reflection: nothing in the game may ask for all of them.
     */
    private static Set<String> components(Entity e) {
        var names = new TreeSet<String>();
        ((Map<?, ?>) field(field(e, "components"), "components")).keySet()
            .forEach(type -> names.add(((Class<?>) type).getSimpleName()));
        return names;
    }

    /**
     * How many things there are in {@code world}, but for the pictures of where something reached, which only fade.
     */
    private static long things(World world) {
        return ((Collection<?>) field(world, "entities")).stream()
            .filter(e -> !components((Entity) e).equals(A_FLASH)).count();
    }

    private static Object field(Object of, String name) {
        try {
            var field = of.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(of);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }

    private static List<Class<?>> perks(Entity body) {
        return body.getComponent(PerksComponent.class).orElseThrow().all().stream().<Class<?>>map(Perk::getClass).toList();
    }

    /**
     * That {@code body} has the stats, perks, combos and upgrades of one that never had a skill.
     */
    private static void assertPlain(HeroStart unspent, Entity body) {
        var plain = HeroSheet.of(unspent).spawn(new World(), 1, 1);
        var stats = body.getComponent(StatsComponent.class).orElseThrow();
        for (var stat : Stat.values())
            assertEquals(plain.getComponent(StatsComponent.class).orElseThrow().value(stat), stats.value(stat), 1e-9, stat.name());
        assertEquals(perks(plain), perks(body));
        var abilities = body.getComponent(AbilitiesComponent.class).orElseThrow();
        for (var combo : COMBOS) assertNull(abilities.get(combo), combo);
        assertEquals(List.of(), abilities.upgrades(AbilityUpgrade.class));
        assertEquals(plain.getComponent(HealthComponent.class).orElseThrow().max(),
            body.getComponent(HealthComponent.class).orElseThrow().max(), 1e-9);
        assertEquals(plain.getComponent(ManaComponent.class).orElseThrow().max(),
            body.getComponent(ManaComponent.class).orElseThrow().max(), 1e-9);
    }

    @Test
    void theBuildsHaveEveryKindOfSkill() {
        for (var build : builds().toList()) {
            var ids = List.of(build.start.newSkills().unlockedIds());
            var kinds = SkillTrees.of(build.start.hero());
            assertTrue(ids.stream().anyMatch(id -> kinds.require(id).kind() == SkillKind.CHANGE), "a change in " + build);
            assertTrue(ids.stream().anyMatch(id -> kinds.require(id).kind() == SkillKind.FINAL_FORM), "a final form in " + build);
        }
    }

    @ParameterizedTest
    @MethodSource("builds")
    void itGivesBackAllPointsAndLeavesTheHeroAsOneThatNeverHadASkill(Build build) {
        var world = new World();
        var sheet = HeroSheet.of(build.start);
        var body = sheet.spawn(world, 1, 1);
        var changed = sheet.resetSkills(world, body);
        assertEquals(Set.of(HeroSheet.Part.SKILLS), changed);
        sheet.refresh(body, changed);
        assertEquals(build.points(), sheet.skills().points());
        assertEquals(0, sheet.skills().unlockedIds().length);
        assertPlain(build.unspent(), body);
        assertTrue(sheet.resetSkills(world, body).isEmpty(), "nothing left to forget");

        var saved = HeroSheet.of(sheet.toData().toStart());
        assertEquals(build.points(), saved.skills().points());
        assertEquals(0, saved.skills().unlockedIds().length);
    }

    @ParameterizedTest
    @MethodSource("builds")
    void anotherBuildCanBeUnlockedAfterIt(Build build) {
        var world = new World();
        var sheet = HeroSheet.of(build.start);
        var body = sheet.spawn(world, 1, 1);
        sheet.refresh(body, sheet.resetSkills(world, body));
        for (var id : build.other.newSkills().unlockedIds()) assertFalse(sheet.unlockSkill(id, body).isEmpty(), id);
        assertArrayEquals(build.other.newSkills().unlockedIds(), sheet.skills().unlockedIds());
        assertEquals(build.points(), sheet.skills().points() + sheet.skills().spent());

        var born = HeroSheet.of(build.other).spawn(new World(), 1, 1);
        for (var stat : Stat.values())
            assertEquals(born.getComponent(StatsComponent.class).orElseThrow().value(stat),
                body.getComponent(StatsComponent.class).orElseThrow().value(stat), 1e-9, stat.name());
        assertEquals(perks(born), perks(body));
        for (var combo : COMBOS) assertSame(born.getComponent(AbilitiesComponent.class).orElseThrow().get(combo),
            body.getComponent(AbilitiesComponent.class).orElseThrow().get(combo));
    }

    /**
     * Or learning the skill again would bring back the hits counted before.
     */
    @Test
    void whatAPerkSavedUpIsLost() {
        var world = new World();
        var sheet = HeroSheet.of(Presets.MAXED.startFor(HeroClass.ARCHER));
        var body = sheet.spawn(world, 1, 1);
        assertTrue(perks(body).contains(QuickReload.class));
        var effects = body.getComponent(EffectsComponent.class).orElseThrow();
        effects.apply(body.getComponent(StatsComponent.class).orElseThrow(), Effects.QUICK_RELOAD, 10, 3);
        sheet.resetSkills(world, body);
        assertFalse(effects.has(Effects.QUICK_RELOAD));
    }

    /**
     * Each ability of each build cast beside an orc, then forgotten at once, in the middle of it or soon after: what it
     * left on the hero and in the world is gone. Only the shield of a dome fades as it does whenever a dome is gone,
     * which nothing tells from that of a friend's.
     */
    @ParameterizedTest
    @MethodSource("builds")
    void nothingOfACastGoesOn(Build build) {
        for (var combo : COMBOS) for (int ticks : new int[]{0, 2, 8, 20, 45, 100}) {
            var name = build + " " + combo + " after " + ticks + " ticks";
            var level = Level.parse("..........", "..........", "..P.......", "..........", "..........");
            var match = new Match(new Place(RoomId.spine(1), level, Map.of(), null, LevelRules.RUN), new LevelState(7),
                PartySize.SOLO, new RecordingOutbox(1), new SplittableRandom(1), new GameRecord());
            var player = new Player("pc", "p", HeroSheet.of(build.start));
            match.enter(1, player);
            match.tick(Network.TICK);
            var orc = EnemySpawner.spawn(match.world(), Enemies.ORC, 5, 2);
            orc.getComponent(HealthComponent.class).orElseThrow().setMax(1e9);
            orc.getComponent(HealthComponent.class).orElseThrow().set(1e9);
            match.tick(Network.TICK);
            var hero = player.hero;
            var before = components(hero);
            long things = things(match.world());
            var ability = hero.getComponent(AbilitiesComponent.class).orElseThrow().get(combo);
            if (ability == null) continue;
            ability.cast(match.world(), hero, new Vector3(5, 2, Level.FLOOR_H));
            for (int i = 0; i < ticks; i++) match.tick(Network.TICK);
            double unhurt = orc.getComponent(HealthComponent.class).orElseThrow().current();
            player.sheet.refresh(hero, player.sheet.resetSkills(match.world(), hero));
            for (int i = 0; i < 2; i++) match.tick(Network.TICK);

            assertEquals(unhurt, orc.getComponent(HealthComponent.class).orElseThrow().current(), name);
            var left = components(hero);
            left.removeAll(before);
            left.removeAll(OF_A_HIT);
            assertEquals(Set.of(), left, name);
            var effects = hero.getComponent(EffectsComponent.class).orElseThrow();
            assertEquals(List.of(), effects.active().stream().map(active -> active.def)
                .filter(def -> def != Effects.SHIELDED).toList(), name);
            assertFalse(orc.getComponent(EffectsComponent.class).orElseThrow().has(Effects.MARKED), name);
            assertEquals(things, things(match.world()), name);
            for (int i = 0; i < 1.5f * Network.TICK_RATE; i++) match.tick(Network.TICK);
            assertEquals(List.of(), effects.active(), name);
            assertPlain(build.unspent(), hero);
        }
    }
}
