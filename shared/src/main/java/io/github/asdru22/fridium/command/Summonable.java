package io.github.asdru22.fridium.command;

import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.List;
import java.util.stream.Stream;

/**
 * Whoever {@code /summon} can name: one implementation per kind of content, each asking the {@link Summoner} for its
 * own kind of entity.
 */
public interface Summonable {
    /**
     * The word typed for it.
     */
    String id();

    /**
     * The room it needs where it appears.
     */
    Hitbox hitbox();

    /**
     * Has {@code by} spawn one on (f, g), in tiles.
     */
    Entity summon(Summoner by, float f, float g);

    /**
     * Every enemy, then every NPC.
     */
    static List<Summonable> all() {
        return Stream.<Summonable>concat(Enemies.all().stream().map(Mob::new), Npcs.all().stream().map(Person::new))
            .toList();
    }

    /**
     * Spawns each kind; the server's, as clients only complete the names.
     */
    interface Summoner {
        Entity mob(EnemyDef def, float f, float g);

        Entity npc(NpcDef def, float f, float g);
    }

    record Mob(EnemyDef def) implements Summonable {
        @Override
        public String id() {
            return def.id();
        }

        @Override
        public Hitbox hitbox() {
            return def.hitbox();
        }

        @Override
        public Entity summon(Summoner by, float f, float g) {
            return by.mob(def, f, g);
        }
    }

    record Person(NpcDef def) implements Summonable {
        @Override
        public String id() {
            return def.id();
        }

        @Override
        public Hitbox hitbox() {
            return Hitbox.ACTOR;
        }

        @Override
        public Entity summon(Summoner by, float f, float g) {
            return by.npc(def, f, g);
        }
    }
}
