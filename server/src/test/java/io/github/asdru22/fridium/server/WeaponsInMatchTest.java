package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.combat.perks.SwingAgain;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.perks.Ignite;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.MageWeapons;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.start.HeroStart;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What weapons do that shows only in a whole {@link Match}: what clients are told, and who is rewarded.
 */
class WeaponsInMatchTest {
    private static final int ME = 1;

    private final RecordingOutbox outbox = new RecordingOutbox(ME);
    private final IntMap<Player> players = new IntMap<>();
    private final GameRecord record = new GameRecord();

    /**
     * A room with one orc in it, and a hero of {@code heroClass} with {@code weapon}.
     */
    private Match match(HeroClass heroClass, ItemDef weapon) {
        var sheet = HeroSheet.of(HeroStart.basic(heroClass));
        int hand = InventoryComponent.slotCell(EquipSlot.WEAPON);
        sheet.inventory().remove(hand);
        var item = ItemInstance.plain(weapon);
        sheet.inventory().store(item);
        for (int i = 0; i < InventoryComponent.BAG; i++)
            if (sheet.inventory().get(i).filter(found -> found == item).isPresent()) sheet.inventory().move(i, hand);
        players.put(ME, new Player("me-pc", "me", sheet));
        record.join(ME, "me-pc", "me", heroClass, 0);
        var level = Level.parse("#########", "#.P....O#", "#########");
        var match = new Match(new Place(RoomId.spine(1), level, Map.of(), null, LevelRules.RUN), new LevelState(7),
            PartySize.SOLO, outbox, new SplittableRandom(1), record);
        match.enter(ME, players.get(ME));
        match.tick(Network.TICK);
        return match;
    }

    private static Entity orc(Match match) {
        return match.world().find(AggroComponent.class, HealthComponent.class, (e, a, h) -> true).orElseThrow();
    }

    private static void run(Match match, float seconds) {
        for (int i = 0; i < seconds * Network.TICK_RATE; i++) match.tick(Network.TICK);
    }

    private Protocol.EntityState newest(NetKind kind) {
        Protocol.EntityState newest = null;
        for (int to : new int[]{RecordingOutbox.ALL, ME})
            for (var snapshot : outbox.to(to, Protocol.Snapshot.class))
                for (var e : snapshot.entities) if (e.kind == kind) newest = e;
        assertNotNull(newest);
        return newest;
    }

    /**
     * Attacks what stands at tile {@code f} with input {@code seq}, and returns what the client hears of its hero.
     */
    private Protocol.EntityState attack(Match match, float f, int seq) {
        var input = new Protocol.Input();
        input.seq = seq;
        input.attacks = 1;
        input.aimF = f;
        input.aimG = 1;
        input.aimH = Level.FLOOR_H;
        Asks.input(match, ME, input);
        run(match, 0.1f);
        return newest(NetKind.HERO);
    }

    @Test
    void theClientHearsWhichClickStartedAnAttackAndThatAKillEndedItsWait() {
        var match = match(HeroClass.PALADIN, PaladinWeapons.WAR_AXE);
        var hero = players.get(ME).hero;
        double wait = Combat.cooldown(hero).orElseThrow();
        var swung = attack(match, 7, 5);
        assertEquals(5, swung.attackInput);
        assertEquals(wait, swung.attackWait, 1e-6);
        var refused = attack(match, 7, 9);
        assertEquals(5, refused.attackInput, "still waiting");
        assertEquals(9, refused.inputSeq);

        run(match, (float) wait);
        var orc = orc(match);
        orc.getComponent(HealthComponent.class).orElseThrow().set(1);
        orc.getComponent(TransformComponent.class).orElseThrow().pos
            .set(hero.getComponent(TransformComponent.class).orElseThrow().pos).add(1, 0, 0);
        var killed = attack(match, 7, 12);
        assertFalse(Combat.alive(orc));
        assertEquals(12, killed.attackInput);
        assertEquals(SwingAgain.WAIT, killed.attackWait);
        assertEquals(12, attack(match, 7, 13).attackInput, "the foes hit cannot be hit again yet");
        run(match, SwingAgain.WAIT);
        assertEquals(14, attack(match, 7, 14).attackInput, "long before " + wait + " s");
    }

    @Test
    void aBurnThatKillsRewardsWhoSetItEvenWithANewBodySinceAndShowsOnTheFoe() {
        var match = match(HeroClass.MAGE, MageWeapons.EMBER_STAFF);
        var orc = orc(match);
        // It must live until the fire kills it, far from the hero.
        orc.removeComponent(ChaseAIComponent.class);
        orc.getComponent(HealthComponent.class).orElseThrow().set(8);
        new Ignite(12).onHit(new HitResolver(new SplittableRandom(1)), players.get(ME).hero, orc,
            new Hit(1, false, Hit.Kind.MAGIC).byWeapon());
        run(match, 0.6f);
        assertTrue(List.of(newest(NetKind.ACTOR).effects).contains(Effects.BURNING.id()));

        var me = match.leave(ME).orElseThrow();
        match.enter(ME, me);
        run(match, 0.3f);
        assertTrue(Combat.alive(orc));
        int xp = me.sheet.progress().xp();
        run(match, 3);
        assertFalse(Combat.alive(orc));
        assertEquals(1, record.summary().players[0].kills);
        assertEquals(8, record.summary().players[0].damageDealt, 1e-3);
        assertTrue(me.sheet.progress().xp() > xp || me.sheet.progress().level() > 0, "xp");
    }
}
