package io.github.asdru22.fridium.net;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.strings.Txt;

/**
 * Messages between the server and its clients, sent over a {@link Link}. Each is a plain class with public fields
 * and a no-argument constructor, as Kryo needs; register new ones in {@link Network#register}. Positions are in
 * isometric world space, in tiles, like {@link io.github.asdru22.fridium.components.physics.TransformComponent}.
 */
public final class Protocol {
    private Protocol() {
    }

    /**
     * Server to client, when the game starts and whenever its player moves to another level: the level, as
     * {@link io.github.asdru22.fridium.content.level.LevelFormat} JSON. The client builds its world from it; a
     * {@link Welcome} to its hero follows.
     */
    public static final class LevelData implements Milestone {
        public String json;
    }

    /**
     * Server to every client on a level: one of its tiles changed
     * ({@link io.github.asdru22.fridium.content.level.TileChange}), such as a pillar that fell. Only changes made since
     * the client's {@link LevelData}, which has all earlier ones in it. Sent before the {@link Snapshot} of its tick.
     * <p>
     * A milestone: a snapshot after it may have the client's own hero where the pillar stood. Over WebRTC it could come
     * first, and prediction would go on from inside a wall: it would hold the hero there until this arrives, up to a
     * resend later. So those wait for it, and older ones arriving after it are dropped, which costs nothing, as a newer
     * one follows within {@link Network#SNAPSHOT_EVERY} ticks.
     */
    public static final class TileChanged implements Milestone {
        /**
         * Server tick it changed on, so clients show it when they draw that tick.
         */
        public int tick;
        public int f, g;
        /**
         * Ids of all blocks now on the tile, bottom first, separated by spaces; "" for a hole.
         */
        public String blocks;
    }

    /**
     * Client to server, instead of a {@link Join}: what game is this? Answered with a {@link GameInfo}, or not at all
     * while there is none to join. The client hangs up after it.
     */
    public static final class Probe implements FromClient {
    }

    /**
     * Server to a client that sent a {@link Probe}: the game, for the list of games to join.
     */
    public static final class GameInfo {
        /**
         * The host's {@link WireVersion#CURRENT}.
         */
        public int version;
        /**
         * Name of the player hosting it.
         */
        public String host;
        /**
         * Players seated, and the most it takes.
         */
        public int players, capacity;
        /**
         * Whether it started, so only players with a hero in it may still join.
         */
        public boolean started;
    }

    /**
     * Client to server, once after connecting: take a seat in the room under this name, which the server cleans with
     * {@link PlayerNames#clean}. Answered with a {@link RoomState}, or a {@link Refused}.
     */
    public static final class Join implements FromClient {
        /**
         * Id of the player's computer ({@link io.github.asdru22.fridium.client.DeviceId}), by which the host knows its
         * hero. Other players never get it: it would let them take that hero.
         */
        public String device;
        /**
         * What the player is called, for display only.
         */
        public String name;
        /**
         * The player's {@link WireVersion#CURRENT}; the server refuses any other than its own.
         */
        public int version;
    }

    /**
     * Server to one client: it may not join, and why. The client leaves.
     */
    public static final class Refused {
        /**
         * Key of the string that says why, so each player reads it in its language. A key this copy does not have comes
         * from a host of another version.
         */
        public String reason;
    }

    /**
     * Server to every seated client, whenever someone sits, picks, drops a hero or leaves, and when the game is over and
     * someone asks to play again: the players in join order. Each client gets its own copy, with {@link #you} its index.
     */
    public static final class RoomState {
        public String[] names;
        /**
         * Each player's hero, null for one not picked yet.
         */
        public HeroClass[] heroes;
        /**
         * Index of the host, who starts the game, and of the client this copy went to.
         */
        public int host, you;
        /**
         * Whether everyone has a hero, and in a saved game one of them lives, so the host may start.
         */
        public boolean ready;
        /**
         * Whether the host started: a {@link LevelData} follows. False again once everyone asked to play again, which
         * brings them back to the room.
         */
        public boolean started;
        /**
         * How many of the players asked to {@link PlayAgain} since the game is over.
         */
        public int again;
        /**
         * Players of a saved game who have not joined yet, and the hero kept for each.
         */
        public String[] away;
        public HeroClass[] awayHeroes;
    }

    /**
     * Client to server, in the room: play this hero, or none when null. Ignored if another player has it.
     */
    public static final class PickHero implements FromClient {
        public HeroClass hero;
    }

    /**
     * Host's client to server: take an away player's hero out of the game, out of its save too, so the doors stop
     * waiting for it. Ignored from anyone else, or for a player who is not away.
     */
    public static final class LeaveBehind implements FromClient {
        /**
         * Index, in the list of players the doors wait for, of the away player whose hero is taken out of the game, and
         * its name, which must still be there: names may repeat, and the list may have changed meanwhile.
         */
        public int index;
        public String name;
    }

    /**
     * Host's client to server: start the game. Ignored from anyone else, or until every player has a hero.
     */
    public static final class StartMatch implements FromClient {
    }

    /**
     * Client to server, after the {@link GameSummary}: play another game with the same players. Answered with a
     * {@link RoomState}; once every player still there asked, that is the room of the new game.
     */
    public static final class PlayAgain implements FromClient {
    }

    /**
     * Server to client, after its {@link LevelData}: the network id of the client's own hero.
     */
    public static final class Welcome implements Milestone {
        public int heroId;
        /**
         * Which body of the player this is, counted over the whole game: its {@link Input}s name it.
         */
        public int body;
    }

    /**
     * Client to server, every frame: what the player is doing. TCP delivers every message in order, so presses are
     * counted per message and none is lost between server ticks.
     */
    public static final class Input implements FromClient {
        /**
         * The {@link Welcome#body} it is meant for, 0 before there is one: the server ignores one for an earlier body, such
         * as that of the level the party just left.
         */
        public int body;
        /**
         * Movement direction on the f and g axes: unit length, or zero when standing still.
         */
        public float moveF, moveG;
        /**
         * The point aimed at, in tiles: of the surface under the cursor, or the middle of the creature there.
         */
        public float aimF, aimG, aimH;
        /**
         * Counts messages; the server echoes the last one it applied, for the client's prediction.
         */
        public int seq;
        /**
         * Presses since the previous message.
         */
        public int jumps, attacks;
        /**
         * A click combo finished this frame, such as {@code "RRR"}, or null.
         */
        public String combo;
        /**
         * Artefact slots used since the previous message: bit {@code n - 1} for slot {@code n}
         * ({@link io.github.asdru22.fridium.items.EquipSlot#artefactSlot}).
         */
        public int artefacts;
        /**
         * Network id of the thing the player holds the left button on this frame, or -1: a door opens once held for
         * {@link io.github.asdru22.fridium.content.props.PropDef.Hold#seconds} seconds, a grave brings its hero back once held for
         * as long as it says.
         */
        public int held = -1;
    }

    /**
     * Server to client: a prop stands in the level, or something about it changed. Each client is told of every prop it
     * may see once, after its {@link LevelData}, and again only when what this says of one is no longer so. Props that
     * change all the time are in the {@link Snapshot}s instead
     * ({@link io.github.asdru22.fridium.content.props.PropDef#live}).
     */
    public static final class PropState {
        /**
         * Server tick it came or changed on, so clients show it when they draw that tick.
         */
        public int tick;
        /**
         * It stood there before the client came: it is shown at once, and nothing is heard.
         */
        public boolean standing;
        /**
         * Its network id, as {@link EntityState#id}. What has that id never becomes another {@link #prop} and never
         * names anything else.
         */
        public int id;
        /**
         * Id of its {@link io.github.asdru22.fridium.content.props.PropDef}.
         */
        public String prop;
        /**
         * What it names, which may decide how it looks: the {@link io.github.asdru22.fridium.content.props.DoorLook} of
         * a door, the id of the NPC it is, the player whose grave it is,
         * {@link io.github.asdru22.fridium.content.props.Props#ASHES} for a campfire that burnt out. Null for one that
         * names nothing.
         */
        public String names;
        public float f, g, h;
        /**
         * As {@link EntityState#facing}; 0 for one that looks the same from everywhere.
         */
        public byte facing;
        /**
         * For a door: names of the players it waits for, empty when it is open; null for anything else.
         */
        public String[] waiting;
        /**
         * For a door: a fight keeps it shut.
         */
        public boolean shut;
        /**
         * The circle on the floor around it, as {@link EntityState#radius}; 0 radius without one.
         */
        public float radius;
        public int areaOutline, areaFill;
        public boolean areaPulse;
    }

    /**
     * Server to client: a prop it was told of ({@link PropState}) is gone, for this client at least, as a chest its
     * player opened.
     */
    public static final class PropGone {
        /**
         * Server tick it went on, so clients take it away when they draw that tick.
         */
        public int tick;
        public int id;
    }

    /**
     * Server to clients: the state of every networked entity at one server tick, but for the props in
     * {@link PropState}s.
     */
    public static final class Snapshot implements Fleeting {
        public int tick;
        public EntityState[] entities;
    }

    /**
     * One entity in a {@link Snapshot}. Fields the entity's kind does not use stay 0.
     */
    public static final class EntityState {
        public int id;
        public NetKind kind;
        /**
         * Name of the sprite to draw within {@link #kind}, or null; see
         * {@link io.github.asdru22.fridium.components.net.NetKindComponent}.
         */
        public String look;
        /**
         * For a prop ({@link NetKind#PROP}): what it names, such as the id of the totem it is. Null for one that names
         * nothing, and for all else.
         */
        public String names;
        /**
         * Sprite and shadow size, 1 for normal.
         */
        public float scale;
        public float f, g, h;
        /**
         * Velocity in tiles per second: drives walk animations and arrow pointing.
         */
        public float vf, vg, vh;
        /**
         * Ordinal of {@link io.github.asdru22.fridium.components.physics.FacingComponent.Direction}.
         */
        public byte facing;
        public float health, maxHealth, mana, maxMana;
        /**
         * Damage its shield takes before its health
         * ({@link io.github.asdru22.fridium.components.combat.AbsorbComponent}); 0 without one.
         */
        public float absorb;
        /**
         * {@link io.github.asdru22.fridium.components.combat.LevelComponent#level}; 0 for an entity without a level.
         */
        public int level;
        /**
         * The side it fights on, or null for an entity without a team.
         */
        public Team team;
        /**
         * Nothing can kill it, so it shows no health bar.
         */
        public boolean unkillable;
        public boolean dying;
        /**
         * Seconds the dash it is in will still move it; 0 when it does not dash.
         */
        public float dashLeft;
        /**
         * Whether a dash kicks up dust this tick: it is on the floor.
         */
        public boolean dashDust;
        /**
         * For a hero: the last {@link Input#seq} of its player the server applied before this tick.
         */
        public int inputSeq;
        /**
         * Counts attacks started, so a client plays one attack animation each time it changes.
         */
        public int attackSeq;
        /**
         * For a circle on the floor ({@link io.github.asdru22.fridium.content.AreaLook}): its radius in tiles, outline
         * and fill colours as RGBA8888 and whether it pulses; 0 radius otherwise.
         */
        public float radius;
        public int areaOutline, areaFill;
        public boolean areaPulse;
        /**
         * For a dome over the floor ({@link io.github.asdru22.fridium.content.DomeLook}): its radius in tiles, its
         * colours as RGBA8888 and whether it pulses; 0 radius otherwise.
         */
        public float domeRadius;
        public int domeBottom, domeMiddle, domeTop, domeEdge;
        public boolean domePulse;
        /**
         * For a hero: the {@link Input#seq} of the click its latest attack started with (0 before the first), and the
         * seconds that attack makes the next one wait in all
         * ({@link io.github.asdru22.fridium.combat.AttackClock#wait}).
         */
        public int attackInput;
        public float attackWait;
        /**
         * For a hero charging a Light Beam ({@link io.github.asdru22.fridium.components.ability.ChargeComponent}): how
         * full it is, up to 1, and up to 2 beyond that; 0 while it charges none.
         */
        public float charge;
        /**
         * For a hero holding an endless Light Beam ({@link io.github.asdru22.fridium.components.ability.BeamComponent}):
         * where it stops, as f, g and h, and how many times as strong as it began it is; null otherwise.
         */
        public float[] beam;
        /**
         * For an entity that swings a weapon: how far its attacks reach, in tiles; 0 otherwise.
         */
        public float reach;
        /**
         * Ids of the {@link io.github.asdru22.fridium.content.effects.Effects} it has, with how far each is through its
         * time, from 0 to 1 ({@link io.github.asdru22.fridium.components.combat.EffectsComponent.Active#progress}). Null
         * while it has none.
         */
        public String[] effects;
        public float[] effectProgress;
        /**
         * Seconds each of {@link #effects} lasts in all, so a client can tell the seconds left.
         */
        public float[] effectDuration;
        /**
         * How strong each of {@link #effects} is, 1 as defined
         * ({@link io.github.asdru22.fridium.components.combat.EffectsComponent.Active#power}).
         */
        public float[] effectPower;
        /**
         * For a hero: ids of its running cooldowns ({@link io.github.asdru22.fridium.combat.Cooldowns}), with the
         * seconds each has left and lasts in all. Null while none runs.
         */
        public String[] cooldowns;
        public float[] cooldownLeft, cooldownTotal;
        /**
         * For a hero: walking speed and upward jump speed, in tiles per second, so its client predicts it with them.
         */
        public float moveSpeed, jumpSpeed;
        /**
         * For a hero: jumps it may make in the air before it lands again, and those it made since it last stood on the
         * ground, so its client replays its inputs with as many left as the server had.
         */
        public int airJumps, airJumpsUsed;
        /**
         * For a pile of coins: how many it is worth; 0 for anything else.
         */
        public int amount;
        /**
         * For a hero holding a door or a grave: how far the hold is, from 0 to 1 when the door opens or the grave's
         * hero comes back; 0 for anything else.
         */
        public float hold;
        /**
         * For a mob: how many times it was taunted
         * ({@link io.github.asdru22.fridium.components.ai.AggroComponent#taunts}); a change shows the taunt mark over it.
         */
        public int taunts;
        /**
         * Foes cannot see it ({@link io.github.asdru22.fridium.components.ai.HiddenComponent}), so it is drawn faint.
         */
        public boolean hidden;
        /**
         * It faces where it aims and not where it walks
         * ({@link io.github.asdru22.fridium.components.control.FaceAimComponent}).
         */
        public boolean facesAim;
        /**
         * For an entity with its guard up ({@link io.github.asdru22.fridium.components.combat.GuardComponent}): degrees
         * it blocks in all, and the unit vector it points along on the f and g axes; 0 arc otherwise.
         */
        public float guardArc;
        public float guardF, guardG;
        /**
         * For a mob linked to others ({@link io.github.asdru22.fridium.components.combat.SpearWallComponent}): ids of
         * those with a higher id than its own, so each pair is sent once. Null when there are none.
         */
        public int[] links;
        /**
         * For a hero whose grappling hook is out ({@link io.github.asdru22.fridium.components.ability.HookComponent}):
         * where the hook is, as f, g and h. Null otherwise.
         */
        public float[] hook;
        /**
         * For a mob that announced a rush ({@link io.github.asdru22.fridium.components.combat.RushComponent}): where it
         * will stop, how far to each side of its line it hits, in tiles, and how far it is wound up, from 0 to 1 once it
         * runs. 0 width otherwise.
         */
        public float rushF, rushG, rushH, rushWidth, rushCharge;
        /**
         * For a mob that announced a slam ({@link io.github.asdru22.fridium.components.combat.SlamComponent}): how far
         * around it reaches, in tiles, and how far it is wound up, from 0 to 1. 0 radius otherwise.
         */
        public float slamRadius, slamCharge;
        /**
         * For a boss ({@link io.github.asdru22.fridium.components.combat.BossComponent}): its id among
         * {@link io.github.asdru22.fridium.content.enemies.Enemies}; null for anyone else.
         */
        public String boss;
    }

    /**
     * Server to clients: a hit landed or was avoided, for the flash, damage number, health bar and camera shake.
     */
    public static final class HitEvent {
        /**
         * Server tick the hit landed on, so clients show it when they draw that tick.
         */
        public int tick;
        public int targetId;
        public float amount;
        public boolean crit;
        public Hit.Kind kind;
        /**
         * Whether it landed. If not, {@link #amount} is 0 and clients show "DODGE!" or "BLOCK!".
         */
        public Hit.Result result;
        /**
         * Whether the client's player dealt or took it, itself or through a pet or totem: only then its number or word
         * shows. Everyone sees the rest.
         */
        public boolean yours;
    }

    /**
     * Server to clients: an entity got health back, for the heal number.
     */
    public static final class HealEvent {
        /**
         * Server tick it was healed on, so clients show it when they draw that tick.
         */
        public int tick;
        public int targetId;
        /**
         * Health the client's player got back, itself or through a pet or totem, or gave the target. 0 for a heal
         * between others, which shows no number.
         */
        public float amount;
    }

    /**
     * Server to clients: a projectile struck a target, the ground or a wall, for the look's impact effect.
     */
    public static final class Impact {
        /**
         * Server tick it happened on, so clients show it when they draw that tick.
         */
        public int tick;
        /**
         * Name of the projectile's {@link io.github.asdru22.fridium.content.projectiles.ProjectileStyle}.
         */
        public String look;
        /**
         * Where, in tiles.
         */
        public float f, g, h;
        /**
         * Unit vector of the flight, on the f and g axes.
         */
        public float df, dg;
    }

    /**
     * Client to server: spend skill points on the skill with this id. The server checks its requirements and cost,
     * and ignores the request if they are not met.
     */
    public static final class UnlockSkill implements FromClient {
        public String id;
    }

    /**
     * Server to one client: its skill points left and the ids of the skills it unlocked, in unlock order. Sent with
     * each {@link Welcome}, after every unlock and after a {@link ResetSkills}.
     */
    public static final class SkillState {
        public int points;
        public String[] unlocked;
    }

    /**
     * Server to client, after its {@link Welcome} and whenever any of it changes: its player's level, XP gained since
     * the last level-up, XP the next level takes (0 at the level cap) and coins.
     */
    public static final class ProgressState {
        public int level;
        public int xp;
        public int xpToNext;
        public int coins;
    }

    /**
     * Server to one client, after its {@link Welcome} and whenever any of it changes: the base stats of its player's hero
     * that were changed for good, each with its value at the same index. All others are those of its class.
     */
    public static final class BaseStatState {
        public Stat[] stats;
        public float[] values;
    }

    /**
     * Server to one client: its player earned {@code amount} XP for its share of a mob that died at {@code f, g, h},
     * in world tiles. The XP is already given (a {@link ProgressState} follows); the client only shows XP dust flying
     * from there to its hero when it draws {@code tick}.
     */
    public static final class XpGained {
        public int tick;
        public float f, g, h;
        public int amount;
    }

    /**
     * Client to server: swap the items in two inventory cells, numbered as in
     * {@link io.github.asdru22.fridium.components.inventory.InventoryComponent}. The server checks the move and ignores
     * it if an item would land in a slot it does not fit or its hero cannot use.
     */
    public static final class MoveItem implements FromClient {
        public int from, to;
    }

    /**
     * Client to server: the player clicked the thing in the world with this network id, an item to take or a prop such as
     * a chest to open. The server checks that its hero is close enough (and, for an item, has room) and ignores the click
     * if not.
     */
    public static final class Interact implements FromClient {
        public int id;
    }

    /**
     * Server to one client: its hero took the item lying in the world with this network id. The client shows it flying
     * to the hero; the item is gone from the snapshots that follow.
     */
    public static final class PickedUp {
        public int id;
    }

    /**
     * Server to one client: its hero took {@code amount} coins from the pile lying in the world with network id
     * {@code id} (-1 if the client was never sent it). The coins are already given (a {@link ProgressState} follows);
     * the client only shows them flying to its coin counter.
     */
    public static final class CoinsGained {
        public int id;
        public int amount;
    }

    /**
     * Client to server: sell the item in this bag cell for its
     * {@link io.github.asdru22.fridium.content.items.ItemDef#value}. The server ignores it for an empty cell, an
     * equip slot, or a cell that holds another item by now than its player saw.
     */
    public static final class SellItem implements FromClient {
        public int cell;
        /**
         * The {@link io.github.asdru22.fridium.items.ItemInstance#stamp} of the item the player saw there.
         */
        public int seen;
    }

    /**
     * Client to server: throw the item in this bag cell on the ground, for any hero to take. The server ignores it for
     * an empty cell, an equip slot, a dying hero, or a cell that holds another item by now than its player saw, and
     * answers with a {@link Denied} where nothing lying on the ground is kept, as in the lobby.
     */
    public static final class DropItem implements FromClient {
        public int cell;
        /**
         * The {@link io.github.asdru22.fridium.items.ItemInstance#stamp} of the item the player saw there.
         */
        public int seen;
    }

    /**
     * One item instance, as {@link io.github.asdru22.fridium.items.ItemInstance#toData} writes it and
     * {@link io.github.asdru22.fridium.items.ItemInstance#of} reads it back.
     */
    public static final class ItemData {
        /**
         * {@link io.github.asdru22.fridium.content.items.ItemDef#id}.
         */
        public String id;
        /**
         * The depth it dropped at, from 1.
         */
        public int level;
        /**
         * Enchantment ids, and the level of each at the same index.
         */
        public String[] enchants;
        public int[] levels;
        /**
         * Enchantment ids an enchanter offers for it, and the level of each at the same index; null if none saw it yet,
         * empty if nothing is left to offer.
         */
        public String[] offers;
        public int[] offerLevels;
        /**
         * Names these offers: sent back with a purchase, so one made of offers no longer there is refused.
         */
        public int ticket;
    }

    /**
     * Server to one client: the item in every inventory cell, null for empty ones. Sent with each {@link Welcome}
     * and after every move. Only to the player whose items they are, offers included.
     */
    public static final class InventoryState {
        public ItemData[] cells;
    }

    /**
     * Server to one client: the result of its last combo. The client words it, such as "Dash Cast" or "Not enough
     * mana".
     */
    public static final class CastResult {
        /**
         * The id of the ability the combo is bound to ({@code Abilities.get}), or of the artefact used
         * ({@code Items.get}, with {@link #artefact} set).
         */
        public String ability;
        /**
         * Whether {@link #ability} names an artefact item rather than an ability.
         */
        public boolean artefact;
        public Outcome outcome;

        public enum Outcome {
            CAST(false), NO_MANA(true), ON_COOLDOWN(true),
            /**
             * The ability needs someone to cast it on, and nobody is where it was aimed.
             */
            NO_TARGET(true),
            /**
             * It was aimed nearer to the caster than the ability works.
             */
            TOO_CLOSE(true);

            /**
             * Whether the ability was refused: the HUD shows it as a failure.
             */
            public final boolean failed;

            Outcome(boolean failed) {
                this.failed = failed;
            }
        }
    }

    /**
     * Server to one client: what its player tried is not theirs to do, such as a lobby door only the host may open. The
     * client shows the reason as it shows a refused cast.
     */
    public static final class Denied {
        public Txt reason;
    }

    /**
     * Host's client to server: run this command line ({@link io.github.asdru22.fridium.command.Syntaxes}). Answered with
     * a {@link CommandReply}, a refusal for anyone else.
     */
    public static final class Command implements FromClient {
        public String line;
    }

    /**
     * Server to one client: what its {@link Command} did, or why it did nothing.
     */
    public static final class CommandReply {
        public Txt text;
        /**
         * What fills the placeholders of {@link #text}: numbers and content ids, as they are typed in commands.
         */
        public String[] args;
        public boolean failed;
    }

    /**
     * Server to one client: the window of an NPC opens for its player, as it clicked one in reach, or closes, as its
     * hero died or walked away. What the window shows is sent before it opens.
     */
    public static final class NpcVisit {
        /**
         * What {@link #npc} is when the window closes.
         */
        public static final int NONE = -1;
        /**
         * Network id of the NPC, or {@link #NONE}.
         */
        public int npc;
        /**
         * The NPC's id in {@link io.github.asdru22.fridium.content.npcs.Npcs}, or null when the window closes.
         */
        public String kind;
    }

    /**
     * Client to server: the player closed the NPC's window.
     */
    public static final class LeaveNpc implements FromClient {
    }

    /**
     * Server to one client whose player has a merchant's window open: all the merchant sells, as the window opens and
     * whenever anyone buys. Whole each time, so nothing has to be put together from several messages.
     */
    public static final class StockState {
        /**
         * Network id of the merchant.
         */
        public int npc;
        /**
         * The item in each entry, or null where it was sold. An entry keeps its index for good.
         */
        public ItemData[] items;
        /**
         * What each entry costs in coins.
         */
        public int[] prices;
    }

    /**
     * Client to server: buy what is in entry {@link #entry} of the stock of the merchant with network id {@link #npc}.
     * It never names an item or a price, which are for the server to say. A {@link StockState} answers it, or a
     * {@link Denied}.
     */
    public static final class BuyItem implements FromClient {
        public int npc, entry;
    }

    /**
     * Client to server: buy offer number {@link #offer}, from 0, for the item in inventory cell {@link #cell}, of the
     * enchanter with network id {@link #npc}. It never names an enchantment or a price, which are for the server to say,
     * but the offers its player saw ({@link ItemData#ticket}): if they are not that cell's any more, as after a move or a
     * purchase, the server ignores it. Else an {@link InventoryState} and a {@link ProgressState} answer it, or a
     * {@link Denied}.
     */
    public static final class BuyOffer implements FromClient {
        public int npc, cell, offer, ticket;
    }

    /**
     * Server to one client whose player opens a blacksmith's window: what its items can be raised to there.
     */
    public static final class SmithState {
        /**
         * The depth being played, from 1, or 0 where nothing can be raised, as on a level that is no room of the run.
         */
        public int depth;
    }

    /**
     * Client to server: have the blacksmith with network id {@link #npc} raise the item in inventory cell {@link #cell}
     * to level {@link #to}. It never names a price, which is for the server to say, but the item and the level its player
     * saw: if that cell holds anything else by now, as after a move, a sale or a click before this one, or the level is not
     * the depth being played, the server ignores it. Else an {@link InventoryState} and a {@link ProgressState} answer it,
     * or a {@link Denied}.
     */
    public static final class RaiseItem implements FromClient {
        public int npc, cell, to;
        /**
         * The {@link io.github.asdru22.fridium.items.ItemInstance#stamp} of the item as the last {@link InventoryState}
         * had it. Not the item itself: what a client sends holds no arrays, as reading one costs what it claims to hold.
         */
        public int seen;
    }

    /**
     * Client to server: have the Druid with network id {@link #npc} reset the player's skill tree. A {@link SkillState}
     * answers it, unless there is no skill to forget.
     */
    public static final class ResetSkills implements FromClient {
        public int npc;
    }

    /**
     * Server to every client, once, when the last living hero of a game outside the lobby has died: what each player
     * did in the game. The client shows it instead of the level, which the server stops.
     */
    public static final class GameSummary {
        /**
         * Every player of the game, those who left included, in the order they sat down in the room.
         */
        public PlayerSummary[] players;
        /**
         * One award per {@link AwardKind}, in its order.
         */
        public Award[] awards;
        /**
         * How long the game lasted since the players left the lobby, in seconds.
         */
        public float seconds;
        /**
         * Deepest depth the party reached, 0 if it never left the lobby.
         */
        public int depth;
    }

    /**
     * One player's totals in a {@link GameSummary}. Health in hit points, time in seconds.
     */
    public static final class PlayerSummary {
        public String name;
        public HeroClass hero;
        public int level;
        public float damageDealt, damageTaken, healed;
        public int kills, deaths, coins, xp, abilities;
        public float manaSpent;
    }

    /**
     * Who leads one {@link AwardKind} of a {@link GameSummary}: {@code winners} are indices into
     * {@link GameSummary#players}, several on a tie, none when nobody scored above 0.
     */
    public static final class Award {
        public AwardKind kind;
        public int[] winners;
        public float value;
    }
}
