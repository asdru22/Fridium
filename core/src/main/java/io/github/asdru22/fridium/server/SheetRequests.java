package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Protocol;

import java.util.EnumSet;

/**
 * What a client asks to change on its player's {@link HeroSheet}, in the character window: its skills and what is in
 * its bag. Only for a hero that is in the world; the sheet says what is allowed, and what is not does nothing. Tick
 * thread only.
 */
final class SheetRequests {
    /**
     * Tiles from its hero a dropped item lands, within {@link Item#REACH}.
     */
    private static final float DROP_DISTANCE = 1.5f;

    private final World world;
    private final Roster roster;

    SheetRequests(World world, Roster roster) {
        this.world = world;
        this.roster = roster;
    }

    /**
     * Adds what each of these messages does, by connection id.
     */
    void listen(MessageHandlers<Integer> handlers) {
        handlers
            .on(Protocol.UnlockSkill.class, (id, m) -> unlockSkill(id, m.id))
            .on(Protocol.MoveItem.class, (id, m) -> moveItem(id, m.from, m.to))
            .on(Protocol.SellItem.class, (id, m) -> sell(id, m.cell))
            .on(Protocol.DropItem.class, (id, m) -> drop(id, m.cell));
    }

    /**
     * Spends the player's points on a skill of its hero, if its requirements and cost allow; otherwise does nothing.
     */
    private void unlockSkill(int connection, String id) {
        roster.withBody(connection).ifPresent(player -> {
            var changed = player.sheet.unlockSkill(id, player.hero);
            if (!changed.isEmpty()) Log.info("Server", player.name + " unlocked " + id);
            roster.changed(connection, player, changed);
        });
    }

    /**
     * Swaps two inventory cells of the player's hero, if the items fit where they go; otherwise does nothing.
     */
    private void moveItem(int connection, int from, int to) {
        roster.withBody(connection)
            .ifPresent(player -> roster.changed(connection, player, player.sheet.moveItem(from, to)));
    }

    /**
     * Sells the item in bag cell {@code cell} of the player's hero, as {@link HeroSheet#sell} does; otherwise does
     * nothing.
     */
    private void sell(int connection, int cell) {
        roster.withBody(connection).ifPresent(player -> {
            var item = player.sheet.inventory().get(cell);
            var changed = player.sheet.sell(cell);
            if (!changed.isEmpty()) item.ifPresent(sold ->
                Log.info("Server", player.name + " sold " + sold.def().id() + " for " + sold.def().value()));
            roster.send(connection, player, changed);
        });
    }

    /**
     * Throws the item in bag cell {@code cell} of the player's living hero on the ground in front of it, where it aims,
     * as a public item; does nothing for an empty cell, an equip slot or a dying hero.
     */
    private void drop(int connection, int cell) {
        roster.living(connection).ifPresent(player -> player.sheet.drop(cell).ifPresent(item -> {
            var from = player.hero.getComponent(TransformComponent.class).orElseThrow().pos;
            var aim = player.hero.getComponent(AimComponent.class).orElseThrow().dir;
            Item.toss(world, item, from, aim.x * DROP_DISTANCE, aim.y * DROP_DISTANCE);
            roster.send(connection, player, EnumSet.of(HeroSheet.Part.INVENTORY));
            Log.info("Server", player.name + " dropped " + item.def().id());
        }));
    }
}
