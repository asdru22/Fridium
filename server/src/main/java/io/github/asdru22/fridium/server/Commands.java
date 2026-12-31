package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.command.Arguments;
import io.github.asdru22.fridium.command.CommandException;
import io.github.asdru22.fridium.command.Param;
import io.github.asdru22.fridium.command.Summonable;
import io.github.asdru22.fridium.command.Syntax;
import io.github.asdru22.fridium.command.Syntaxes;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.strings.Txt;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Consumer;

/**
 * What each command of {@link Syntaxes} does in one {@link Match}, always to the player who typed it. Who may use them is
 * the caller's to check. Tick thread only, between ticks.
 */
final class Commands {
    /**
     * Tiles, in each direction, several mobs or NPCs summoned at once are scattered from the spot.
     */
    private static final float SCATTER = 1;
    /**
     * Seconds an effect lasts when the command does not say.
     */
    private static final float EFFECT_SECONDS = 30;
    private static final int MOST_SKILL_POINTS = 9999;

    private final World world;
    private final Level level;
    private final PartySize size;
    /**
     * What the mobs of this match spawn with, summoned ones too.
     */
    private final MobGrowth growth;
    /**
     * What this level makes of its loot: items are given at the level they are found at here, unless the command says
     * otherwise.
     */
    private final LootPlace loot;
    private final SplittableRandom rng;
    /**
     * Told of each NPC summoned, which came too late to meet the party with those of the map.
     */
    private final Consumer<Entity> npcCame;
    private final Summonable.Summoner summoner = new Summonable.Summoner() {
        @Override
        public Entity mob(EnemyDef def, float f, float g) {
            return EnemySpawner.spawn(world, def, f, g, growth, size.mobAbilities());
        }

        @Override
        public Entity npc(NpcDef def, float f, float g) {
            var npc = Npc.spawn(world, def, f, g);
            npcCame.accept(npc);
            return npc;
        }
    };
    private final Map<Syntax, Action> actions = new HashMap<>();

    Commands(World world, Level level, PartySize size, MobGrowth growth, LootPlace loot, SplittableRandom rng,
             Consumer<Entity> npcCame) {
        this.world = world;
        this.level = level;
        this.size = size;
        this.growth = growth.tougher(size.mobHealth());
        this.loot = loot;
        this.rng = rng;
        this.npcCame = npcCame;
        actions.put(Syntaxes.SUMMON, this::summon);
        actions.put(Syntaxes.GIVE, this::give);
        actions.put(Syntaxes.COIN, this::coin);
        actions.put(Syntaxes.XP, this::xp);
        actions.put(Syntaxes.SKILL_POINTS, this::skillPoints);
        actions.put(Syntaxes.HEALTH, this::health);
        actions.put(Syntaxes.HEALTH_KILL, this::kill);
        actions.put(Syntaxes.EFFECT_GIVE, this::giveEffect);
        actions.put(Syntaxes.EFFECT_CLEAR, this::clearEffect);
        actions.put(Syntaxes.STATS, this::stats);
        for (var syntax : Syntaxes.ALL)
            if (!actions.containsKey(syntax)) throw new IllegalStateException("Nothing runs " + syntax.usage());
    }

    /**
     * Runs {@code line} for whoever {@code by} says, and returns the answer to its client.
     */
    Protocol.CommandReply run(String line, Caller by) {
        try {
            var parsed = Syntaxes.parse(line == null ? "" : line);
            return actions.get(parsed.syntax()).run(by, parsed.args());
        } catch (CommandException e) {
            return reply(true, e.reason(), e.args());
        }
    }

    static Protocol.CommandReply reply(boolean failed, Txt text, String... args) {
        var reply = new Protocol.CommandReply();
        reply.failed = failed;
        reply.text = text;
        reply.args = args;
        return reply;
    }

    private static Protocol.CommandReply done(Txt text, Object... args) {
        return reply(false, text, List.of(args).stream().map(Object::toString).toArray(String[]::new));
    }

    /**
     * Mobs and NPCs appear where the hero aims, or at its feet if nothing can stand there. They come from no marker, so a reload
     * loses them.
     */
    private Protocol.CommandReply summon(Caller by, Arguments args) throws CommandException {
        var hero = by.livingBody();
        var pos = hero.getComponent(TransformComponent.class).orElseThrow().pos;
        var target = hero.getComponent(AimComponent.class).orElseThrow().target;
        var who = args.get(Syntaxes.WHO);
        boolean aimed = standable(who.hitbox(), target.x, target.y);
        float f = aimed ? target.x : pos.x, g = aimed ? target.y : pos.y;
        int count = args.find(Syntaxes.COUNT).orElse(1);
        for (int i = 0; i < count; i++) {
            float sf = f + scatter(count), sg = g + scatter(count);
            boolean fits = standable(who.hitbox(), sf, sg);
            var spawned = who.summon(summoner, fits ? sf : f, fits ? sg : g);
            if (aimed || fits) Grounding.ground(level, spawned);
            else Grounding.ground(level, spawned, pos.z);
        }
        return done(Txt.COMMAND_SUMMONED, who.id(), count);
    }

    private float scatter(int count) {
        return count == 1 ? 0 : (float) rng.nextDouble(-SCATTER, SCATTER);
    }

    private boolean standable(Hitbox body, float f, float g) {
        return level.inside(Ground.tile(f), Ground.tile(g))
            && Collision.fits(level, body, f, g, level.topAt(f, g), 0);
    }

    /**
     * As many as the bag has room for.
     */
    private Protocol.CommandReply give(Caller by, Arguments args) throws CommandException {
        var item = args.get(Syntaxes.ITEM);
        int level = args.find(Syntaxes.ITEM_LEVEL).orElse(loot.level());
        int given = by.player().sheet.give(ItemInstance.plain(item, level), args.find(Syntaxes.COUNT).orElse(1));
        if (given == 0) throw new CommandException(Txt.COMMAND_BAG_FULL);
        by.changed(Set.of(HeroSheet.Part.INVENTORY));
        return done(Txt.COMMAND_GAVE, item.id(), level, given);
    }

    private Protocol.CommandReply coin(Caller by, Arguments args) {
        var sheet = by.player().sheet;
        by.changed(sheet.setCoins(changed(sheet.progress().coins(), args, Syntaxes.MOST)));
        return done(Txt.COMMAND_COINS, sheet.progress().coins());
    }

    /**
     * Counts all XP since level 0, so the level follows it both ways.
     */
    private Protocol.CommandReply xp(Caller by, Arguments args) {
        var sheet = by.player().sheet;
        by.changed(sheet.setTotalXp(changed(sheet.progress().totalXp(), args, Syntaxes.MOST)));
        return done(Txt.COMMAND_XP, sheet.progress().level(), sheet.progress().totalXp());
    }

    private Protocol.CommandReply skillPoints(Caller by, Arguments args) {
        var sheet = by.player().sheet;
        by.changed(sheet.setSkillPoints(changed(sheet.skills().points(), args, MOST_SKILL_POINTS)));
        return done(Txt.COMMAND_SKILL_POINTS, sheet.skills().points());
    }

    /**
     * {@code current} changed as {@code args} say, from 0 to {@code most}.
     */
    private static int changed(int current, Arguments args, int most) {
        return Math.clamp(args.get(Syntaxes.CHANGE).apply(current, args.get(Syntaxes.AMOUNT)), 0, most);
    }

    /**
     * Never kills: at least 1 health is left, and at most the hero's maximum.
     */
    private Protocol.CommandReply health(Caller by, Arguments args) throws CommandException {
        var health = livingHealth(by);
        double asked = args.get(Syntaxes.CHANGE).apply(Math.round(health.current()), args.get(Syntaxes.AMOUNT));
        health.set(Math.max(1, asked));
        return done(Txt.COMMAND_HEALTH, Math.round(health.current()), Math.round(health.max()));
    }

    /**
     * The hero dies as from a hit, whatever would block or survive one.
     */
    private Protocol.CommandReply kill(Caller by, Arguments args) throws CommandException {
        livingHealth(by).set(0);
        return done(Txt.COMMAND_KILLED);
    }

    /**
     * The health of the caller's hero; a dying one is refused, as health given back would leave it neither dead nor
     * alive.
     */
    private static HealthComponent livingHealth(Caller by) throws CommandException {
        var hero = by.livingBody();
        var health = hero.getComponent(HealthComponent.class).orElseThrow();
        if (health.isDead() || hero.hasComponent(DyingComponent.class))
            throw new CommandException(Txt.COMMAND_NO_HERO);
        return health;
    }

    /**
     * An effect the hero already has is ended first, so it gets exactly the time and strength asked for.
     */
    private Protocol.CommandReply giveEffect(Caller by, Arguments args) throws CommandException {
        var hero = by.livingBody();
        var fx = hero.getComponent(EffectsComponent.class).orElseThrow();
        var stats = hero.getComponent(StatsComponent.class).orElseThrow();
        var effect = args.get(Syntaxes.EFFECT);
        float seconds = args.find(Syntaxes.SECONDS).orElse(EFFECT_SECONDS);
        float amplifier = args.find(Syntaxes.AMPLIFIER).orElse(1f);
        fx.end(stats, effect);
        fx.apply(stats, effect, seconds, amplifier);
        return done(Txt.COMMAND_EFFECT_GIVEN, effect.id(), Param.Decimal.plain(seconds),
            Param.Decimal.plain(amplifier));
    }

    /**
     * Ends the effect named, or every one.
     */
    private Protocol.CommandReply clearEffect(Caller by, Arguments args) throws CommandException {
        var hero = by.livingBody();
        var fx = hero.getComponent(EffectsComponent.class).orElseThrow();
        var stats = hero.getComponent(StatsComponent.class).orElseThrow();
        var only = args.find(Syntaxes.EFFECT);
        var ended = fx.active().stream().map(a -> a.def).filter(def -> only.isEmpty() || only.get() == def).toList();
        if (ended.isEmpty()) throw new CommandException(Txt.COMMAND_NO_EFFECT);
        for (var def : ended) fx.end(stats, def);
        return done(Txt.COMMAND_EFFECTS_CLEARED, ended.size());
    }

    /**
     * Changes a base stat for good, what skills, items and effects add to it left as it is. The answer says both the base
     * and what skills and worn items make of it.
     */
    private Protocol.CommandReply stats(Caller by, Arguments args) throws CommandException {
        var change = args.get(Syntaxes.STAT_CHANGE);
        var amount = args.find(Syntaxes.STAT_AMOUNT);
        if (amount.isPresent() != change.takesAmount)
            throw new CommandException(Txt.COMMAND_USAGE, Syntaxes.STATS.usage());
        var stat = args.get(Syntaxes.STAT);
        var sheet = by.player().sheet;
        var base = sheet.baseStats();
        by.changed(sheet.setBaseStat(stat, change.apply(base.original(stat), base.get(stat), amount.orElse(0f))));
        double total = Hero.stats(base.current(), sheet.skills(), sheet.inventory()).value(stat);
        return done(Txt.COMMAND_STAT, stat.id(), Param.Decimal.plain((float) base.get(stat)),
            Param.Decimal.plain((float) total));
    }

    @FunctionalInterface
    private interface Action {
        Protocol.CommandReply run(Caller by, Arguments args) throws CommandException;
    }

    /**
     * The player who typed a command.
     */
    interface Caller {
        Player player();

        /**
         * Its hero's body in the match's world, or null while it has none.
         */
        Entity body();

        /**
         * Brings its body and client in line with the {@code parts} of its sheet that changed.
         */
        void changed(Set<HeroSheet.Part> parts);

        default Entity livingBody() throws CommandException {
            var body = body();
            if (body == null) throw new CommandException(Txt.COMMAND_NO_HERO);
            return body;
        }
    }
}
