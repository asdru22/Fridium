package io.github.asdru22.fridium.content.props;

import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.level.Ref;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.List;

/**
 * Every prop in the game. Add a new one here to make it known to maps, server and clients; one that maps place needs a
 * spawner too ({@code io.github.asdru22.fridium.server.PropSpawners}).
 */
public final class Props {
    /**
     * Declared before the constants: each registers itself here as {@link PropBuilder#register} builds it.
     */
    static final Registry<String, PropDef> REGISTRY = new Registry<>("prop", PropDef::id);

    /**
     * What a campfire names that burnt out for whoever sees it; a burning one names nothing.
     */
    public static final String ASHES = "ashes";

    /**
     * Gives each player a roll of the loot table it names, once.
     */
    public static final PropDef CHEST = PropDef.builder("chest")
        .sprite(Sprites.PROPS_CHEST)
        .shadow(12)
        .reach(1.5f, 1)
        .mark(0xFFE040FF)
        .departure(Sounds.LOOT_CHEST)
        .placed(Ref.TABLE, LootTables.CHEST_ID)
        .register();
    /**
     * Leads the whole party to another level, leaning on the wall behind it. The server decides where to: on the level a
     * game starts on, into the run; in a room, to the exit it names on the map
     * ({@code io.github.asdru22.fridium.server.route.Exit#name}), else to the next exit in map order. In play it names
     * its {@link DoorLook}.
     */
    public static final PropDef DOOR = PropDef.builder("door")
        .look(PropLook.ofNamed(() -> DoorLook.ALL, DoorLook::named, look -> PropPicture.still(look.open().right())))
        .reach(1.5f, 1)
        .hold(1, Sprites.UI_CURSOR_DOOR)
        .mark(0x5CC7FFFF)
        .placedTurned(Ref.EXIT)
        .register();
    /**
     * Heals each hero once. It names {@link #ASHES} for those it healed.
     */
    public static final PropDef CAMPFIRE = PropDef.builder("campfire")
        .look(new CampfireLook())
        .shadow(12)
        .reach(1.5f, 1)
        .hold(2, Sprites.UI_CURSOR_CAMPFIRE)
        .mark(0xFF9933FF)
        .placed()
        .register();
    /**
     * Opens the window of the {@link NpcDef} it names. It blocks nothing, so it may stand anywhere there is floor.
     */
    public static final PropDef NPC = PropDef.builder("npc")
        .look(PropLook.ofNamed(Npcs::all, Npcs::get, npc -> PropPicture.character(npc.sprite())))
        .shadow(9)
        .reach(1.5f, 1)
        .mark(0xD973FFFF)
        .placed(Ref.NPC)
        .register();
    /**
     * Where a hero died, naming its player; a living teammate holds the button on it, without taking damage, to bring the
     * hero back.
     */
    public static final PropDef GRAVE = PropDef.builder("grave")
        .sprite(Sprites.PROPS_GRAVE)
        .shadow(10)
        .reach(1.5f, 1)
        .hold(5, Sprites.UI_CURSOR_REVIVE)
        .mark(0xEDEDFAFF)
        .register();
    /**
     * A keg of powder a hero placed. Its blast is not seen here: it is an area and an impact of their own, and a keg may
     * also go without one.
     */
    public static final PropDef KEG = PropDef.builder("keg")
        .sprite(Sprites.PROPS_KEG)
        .shadow(8)
        .upright()
        .arrival(Sounds.ABILITY_TOTEM)
        .register();
    /**
     * The {@link TotemDef} it names, planted by a hero. Its health drains for as long as it stands.
     */
    public static final PropDef TOTEM = PropDef.builder("totem")
        .look(PropLook.ofNamed(Totems::all, Totems::get, totem -> PropPicture.still(totem.sprite())))
        .shadow(8)
        .upright()
        .live()
        .arrival(Sounds.ABILITY_TOTEM)
        .register();

    private Props() {
    }

    /**
     * @throws IllegalArgumentException for an unknown id
     */
    public static PropDef get(String id) {
        return REGISTRY.get(id);
    }

    public static List<PropDef> all() {
        return REGISTRY.all();
    }

    /**
     * Those that maps place.
     */
    public static List<PropDef> placeable() {
        return all().stream().filter(prop -> prop.placing() != null).toList();
    }
}
