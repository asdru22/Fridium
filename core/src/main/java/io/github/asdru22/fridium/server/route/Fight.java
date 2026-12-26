package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.route.ContentKind;
import io.github.asdru22.fridium.content.route.MobGroup;
import io.github.asdru22.fridium.content.route.MobGroups;
import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.content.route.RouteTunings;
import io.github.asdru22.fridium.level.MarkerKind;

import java.util.List;
import java.util.SplittableRandom;

/**
 * A fight: groups of mobs that appear at the depth ({@link MobGroups}), until it has as many mobs as its
 * {@link RouteTuning} says, more the deeper the room; more still in the boss's room ({@link RouteTunings#BOSS_FIGHT}).
 * Each group stands together.
 */
final class Fight implements Content {
    @Override
    public ContentKind kind() {
        return ContentKind.FIGHT;
    }

    @Override
    public List<Cluster> clusters(RoomId room, SplittableRandom rng) {
        return groups(room, rng).stream()
            .map(group -> new Cluster(group.mobs().stream().map(Piece::mob).toList())).toList();
    }

    /**
     * Who is in the fight of {@code room}.
     */
    static List<MobGroup> groups(RoomId room, SplittableRandom rng) {
        var size = room.boss() ? RouteTunings.BOSS_FIGHT : RouteTunings.of(room.depth()).fight();
        int count = Math.min(size.most(),
            rng.nextInt(size.min(), size.max() + 1) + (room.depth() - 1) / size.depthsPerMob());
        return MobGroups.fill(room.depth(), count, rng);
    }

    @Override
    public boolean in(Level level) {
        return !level.markers(MarkerKind.MOB).isEmpty();
    }
}
