package io.github.asdru22.fridium.content.route;

import java.util.List;

/**
 * Who stands in the big areas of the run. Areas are counted over the whole run ({@link ZoneDepth#area}), so the last
 * depth of a zone, which is none, neither has any of them nor counts. Several may be due in one area: the merchant is in
 * each, and the enchanter and the blacksmith take turns beside it: the enchanter first, as nothing is below the depth yet
 * in the first area, so a blacksmith could raise nothing there.
 */
public final class AreaNpcs {
    /**
     * @param kind  who
     * @param every in how many areas it stands once
     * @param first the first of them, from 1 to {@code every}
     */
    private record Every(ContentKind kind, int every, int first) {
        boolean due(int area) {
            return area % every == first % every;
        }
    }

    private static final List<Every> ALL = List.of(new Every(ContentKind.MERCHANT, 1, 1),
        new Every(ContentKind.ENCHANTER, 2, 1), new Every(ContentKind.BLACKSMITH, 2, 2));

    private AreaNpcs() {
    }

    /**
     * Who stands in the spine room of {@code depth}.
     */
    public static List<ContentKind> in(ZoneDepth depth) {
        if (depth.area().isEmpty()) return List.of();
        int area = depth.area().getAsInt();
        return ALL.stream().filter(npc -> npc.due(area)).map(Every::kind).toList();
    }
}
