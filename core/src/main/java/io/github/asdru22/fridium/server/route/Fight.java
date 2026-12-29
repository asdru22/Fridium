package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.route.ContentKind;
import io.github.asdru22.fridium.content.route.MobGroups;
import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.content.route.RouteTunings;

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
    public List<Cluster> clusters(RoomRequest request, SplittableRandom rng) {
        int depth = request.room().depth();
        var size = RouteTunings.of(depth).fight();
        int count = Math.min(size.most(),
            rng.nextInt(size.min(), size.max() + 1) + (depth - 1) / size.depthsPerMob());
        return MobGroups.fill(depth, count, rng).stream()
            .map(group -> new Cluster(group.mobs().stream().map(Piece::mob).toList())).toList();
    }

    @Override
    public boolean in(Level level) {
        return level.markers(MarkerKind.MOB).stream().flatMap(at -> level.pool(at.ref()).entries().stream())
            .anyMatch(entry -> !entry.enemy().boss());
    }
}
