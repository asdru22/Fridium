package io.github.asdru22.fridium.content.route;

import java.util.List;

/**
 * Who stands in the big areas of the run. Areas are counted over the whole run ({@link ZoneDepth#area}), so the last
 * depth of a zone, which is none, neither has any of them nor counts. Several may be due in one area.
 */
public final class AreaNpcs {
    /**
     * @param kind  who
     * @param every in which areas: those whose number this divides
     */
    private record Every(ContentKind kind, int every) {
    }

    private static final List<Every> ALL = List.of(new Every(ContentKind.MERCHANT, 2),
        new Every(ContentKind.ENCHANTER, 3));

    private AreaNpcs() {
    }

    /**
     * Who stands in the spine room of {@code depth}.
     */
    public static List<ContentKind> in(ZoneDepth depth) {
        if (depth.area().isEmpty()) return List.of();
        int area = depth.area().getAsInt();
        return ALL.stream().filter(npc -> area % npc.every == 0).map(Every::kind).toList();
    }
}
