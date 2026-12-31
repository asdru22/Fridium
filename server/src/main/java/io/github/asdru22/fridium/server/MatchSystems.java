package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.level.BlockEvents;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.systems.ability.AreaFlashSystem;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.ArtefactSystem;
import io.github.asdru22.fridium.systems.ability.BastionSystem;
import io.github.asdru22.fridium.systems.ability.BeamSystem;
import io.github.asdru22.fridium.systems.ability.ChargeSystem;
import io.github.asdru22.fridium.systems.ability.CooldownSystem;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.ability.HeavyArrowSystem;
import io.github.asdru22.fridium.systems.ability.HeldLightSystem;
import io.github.asdru22.fridium.systems.ability.HookSystem;
import io.github.asdru22.fridium.systems.ability.JudgementSystem;
import io.github.asdru22.fridium.systems.ability.KegSystem;
import io.github.asdru22.fridium.systems.ability.LeapChainSystem;
import io.github.asdru22.fridium.systems.ability.ManaSystem;
import io.github.asdru22.fridium.systems.ability.SanctuarySystem;
import io.github.asdru22.fridium.systems.ability.TotemSystem;
import io.github.asdru22.fridium.systems.ai.AggroSystem;
import io.github.asdru22.fridium.systems.ai.CalledPetSystem;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.ai.LeashSystem;
import io.github.asdru22.fridium.systems.ai.ReinforcementSystem;
import io.github.asdru22.fridium.systems.ai.RoamSystem;
import io.github.asdru22.fridium.systems.animation.AnimationSystem;
import io.github.asdru22.fridium.systems.combat.*;
import io.github.asdru22.fridium.systems.hold.HoldSystem;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.inventory.BlockLootSystem;
import io.github.asdru22.fridium.systems.inventory.ChestSystem;
import io.github.asdru22.fridium.systems.inventory.CoinClumpSystem;
import io.github.asdru22.fridium.systems.inventory.CoinPickupSystem;
import io.github.asdru22.fridium.systems.inventory.MobLootSystem;
import io.github.asdru22.fridium.systems.inventory.PickupSystem;
import io.github.asdru22.fridium.systems.level.DoorLockSystem;
import io.github.asdru22.fridium.systems.level.MobClearSystem;
import io.github.asdru22.fridium.systems.level.StandingSystem;
import io.github.asdru22.fridium.systems.level.StuckKeeperSystem;
import io.github.asdru22.fridium.systems.net.SnapshotSystem;
import io.github.asdru22.fridium.systems.npc.VisitSystem;
import io.github.asdru22.fridium.systems.physics.FacingSystem;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.MovementStatsSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import io.github.asdru22.fridium.systems.progression.XpRewardSystem;

import java.util.SplittableRandom;

/**
 * Every system of one {@link Match}, in the order they run each tick: a new server system goes in at its place here.
 * What they report goes to the match, their {@link Listener}.
 */
final class MatchSystems {
    /**
     * What the match hears from its systems.
     */
    interface Listener extends PlayerInputSystem.Listener, PickupSystem.Listener, CoinPickupSystem.Listener,
        HoldSystem.Listener, XpRewardSystem.Listener {
        /**
         * The hero of the player of {@code connection} starts dying.
         */
        void died(int connection);
    }

    /**
     * Those that wait for what a player clicked on ({@link HeroRequests}).
     */
    final PickupSystem pickups;
    final ChestSystem chests;
    final VisitSystem visits;

    /**
     * Adds them to {@code world}, for a match at {@code place}. {@code snapshots}, the last, is made by the match,
     * which needs its tick, and so is {@code blockLoot}, which {@code blocks} drop into; {@code npcs} hears who visits an NPC.
     */
    MatchSystems(World world, Place place, NavGrids nav, SplittableRandom rng, HitResolver hits, BlockEvents blocks,
                 BlockLootSystem blockLoot, LevelRecorder recorder, Roster roster, Outbox outbox, SnapshotSystem snapshots,
                 VisitSystem.Listener npcs, Listener listener) {
        var level = place.level();
        pickups = new PickupSystem(listener);
        chests = new ChestSystem(
            (chest, connection) ->
                roster.player(connection).map(player -> recorder.chestRolls(chest, player.uid)).orElse(rng),
            roster::uid, roster::heroOf, place.chestLoot(),
            (connection, chest) ->
                roster.player(connection).ifPresent(player -> recorder.opened(chest, player.uid)));
        visits = new VisitSystem(npcs);
        world
            .addSystem(new MovementStatsSystem())
            .addSystem(new CooldownSystem())
            .addSystem(new PlayerInputSystem(level, hits, listener))
            .addSystem(new ChargeSystem(hits.record()))
            .addSystem(new ArtefactSystem(hits))
            .addSystem(new PerkTickSystem())
            .addSystem(new SanctuarySystem())
            .addSystem(new LeashSystem())
            .addSystem(new CalledPetSystem())
            .addSystem(new PillarBoundSystem(level))
            .addSystem(new SlowFieldSystem())
            .addSystem(new EffectRuleSystem())
            .addSystem(new FoesSystem())
            .addSystem(new BastionSystem(hits))
            .addSystem(new AggroSystem())
            .addSystem(new RoamSystem(nav, rng))
            .addSystem(new ChaseSystem(nav, hits))
            .addSystem(new StrikeSystem(rng, hits))
            .addSystem(new HookSystem(level))
            .addSystem(new DashSystem(level, hits))
            .addSystem(new LeapChainSystem())
            .addSystem(new HopSystem(level))
            .addSystem(new RushSystem(rng, level, hits))
            .addSystem(new SlamSystem(rng, level, hits))
            .addSystem(new ReinforcementSystem(level, nav, rng))
            .addSystem(new ReturningArrowSystem())
            .addSystem(new CoinClumpSystem(level))
            .addSystem(new PhysicsSystem(level))
            .addSystem(new StandingSystem(blocks, hits))
            .addSystem(new SpearWallSystem())
            .addSystem(pickups)
            .addSystem(new CoinPickupSystem(level, listener))
            .addSystem(new ProjectileSystem(rng, level, hits))
            .addSystem(new KeptArrowSystem(hits))
            .addSystem(new KegSystem(level, hits))
            .addSystem(new BeamSystem(level, hits))
            .addSystem(new HeldLightSystem())
            .addSystem(new TrapSystem(hits))
            .addSystem(new HitReactionSystem(level))
            .addSystem(new FacingSystem())
            .addSystem(new ManaSystem())
            .addSystem(new EffectSystem())
            .addSystem(new AbsorbSystem())
            .addSystem(new AttackInputSystem(rng, hits))
            .addSystem(new FollowUpSystem(rng, hits))
            .addSystem(new RepeatShotSystem())
            .addSystem(new ShootInputSystem(hits))
            .addSystem(new HeavyArrowSystem(level, hits))
            .addSystem(new ArrowRainSystem(level, rng))
            .addSystem(new HurtingGroundSystem(hits))
            .addSystem(new TotemSystem(hits))
            .addSystem(new BurnSystem(hits))
            .addSystem(new AftermathSystem(hits))
            .addSystem(new AreaFlashSystem())
            .addSystem(new AnimationSystem())
            .addSystem(new JudgementSystem())
            .addSystem(new DeathSystem(listener::died))
            .addSystem(new MobClearSystem(recorder::killed))
            .addSystem(new DoorLockSystem())
            .addSystem(new StuckKeeperSystem(level, nav))
            .addSystem(new MobLootSystem(rng, outbox::connections, roster::uid, roster::heroOf, place.loot()))
            .addSystem(blockLoot)
            .addSystem(new XpRewardSystem(rng, listener))
            .addSystem(chests)
            .addSystem(visits)
            .addSystem(new HoldSystem(listener))
            .addSystem(snapshots);
    }
}
