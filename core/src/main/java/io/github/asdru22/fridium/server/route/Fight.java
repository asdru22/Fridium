package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.route.ContentKind;
import io.github.asdru22.fridium.content.route.MobGroup;
import io.github.asdru22.fridium.content.route.MobGroups;
import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.content.route.RouteTunings;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.random.Weighted;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * A fight: groups of mobs that appear at the depth ({@link MobGroups}), until it has as many mobs as its
 * {@link RouteTuning} says, more the deeper the room. Each group stands together.
 */
final class Fight implements Content {
    @Override
    public ContentKind kind() {
        return ContentKind.FIGHT;
    }

    @Override
    public List<Cluster> clusters(RoomId room, SplittableRandom rng) {
        var size = RouteTunings.of(room.depth()).fight();
        int left = Math.min(size.most(),
            rng.nextInt(size.min(), size.max() + 1) + (room.depth() - 1) / size.depthsPerMob());
        var clusters = new ArrayList<Cluster>();
        while (left > 0) {
            var fitting = MobGroups.fitting(room.depth(), left);
            var group = fitting.isEmpty() ? MobGroups.FILLER : new Weighted<>(fitting, MobGroup::weight).pick(rng);
            clusters.add(new Cluster(group.mobs().stream().map(Piece::mob).toList()));
            left -= group.size();
        }
        return clusters;
    }

    @Override
    public boolean in(Level level) {
        return !level.markers(MarkerKind.MOB).isEmpty();
    }
}
