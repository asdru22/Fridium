package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.Optional;

/**
 * Client side: the small icons the HUD and windows draw beside text, from the {@link SpriteAtlas}.
 */
public final class UiSprites {
    private final SpriteAtlas atlas;
    private final AtlasRegion skillPoint;
    private final AtlasRegion grabCursor;
    private final AtlasRegion lockedDoorCursor;
    private final AtlasRegion sellCursor;
    private final AtlasRegion coin;

    public UiSprites(SpriteAtlas atlas) {
        this.atlas = atlas;
        skillPoint = atlas.region(Sprites.UI_SKILL_POINT);
        grabCursor = atlas.region(Sprites.UI_CURSOR_GRAB);
        lockedDoorCursor = atlas.region(Sprites.UI_CURSOR_DOOR_LOCKED);
        sellCursor = atlas.region(Sprites.UI_CURSOR_SELL);
        // The coin on the floor, facing the player.
        coin = atlas.strip(Sprites.PROPS_COIN, PropSprites.COIN_FRAME_W).first();
    }

    /**
     * The icon of a coin, beside the coin counter.
     */
    public AtlasRegion coin() {
        return coin;
    }

    /**
     * The icon of a skill point, shown before every point count.
     */
    public AtlasRegion skillPoint() {
        return skillPoint;
    }

    /**
     * The icon of {@code skill} in the skill tree, {@code skills/<id>}, if one has been drawn.
     */
    public Optional<AtlasRegion> skill(SkillNode skill) {
        return atlas.find(new SpriteRef("skills/" + skill.id()));
    }

    /**
     * The cursor of every hero over a thing a click would take or open.
     */
    public AtlasRegion grabCursor() {
        return grabCursor;
    }

    /**
     * The cursor of every hero over a door in reach that does not open now.
     */
    public AtlasRegion lockedDoorCursor() {
        return lockedDoorCursor;
    }

    /**
     * The cursor over an item in the bag that a right click would sell.
     */
    public AtlasRegion sellCursor() {
        return sellCursor;
    }

    /**
     * The cursor {@code ref} names, such as that of every hero over a prop in reach that is
     * {@link io.github.asdru22.fridium.content.props.PropDef#hold held} to use it.
     */
    public AtlasRegion cursor(SpriteRef ref) {
        return atlas.region(ref);
    }

    /**
     * The cursor {@code hero}'s player aims with.
     */
    public AtlasRegion cursor(HeroDef hero) {
        return cursor(hero.cursor());
    }
}
