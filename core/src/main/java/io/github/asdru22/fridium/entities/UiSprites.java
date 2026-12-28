package io.github.asdru22.fridium.entities;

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
    private final AtlasRegion doorCursor;
    private final AtlasRegion lockedDoorCursor;
    private final AtlasRegion reviveCursor;
    private final AtlasRegion campfireCursor;
    private final AtlasRegion sellCursor;
    private final AtlasRegion coin;

    public UiSprites(SpriteAtlas atlas) {
        this.atlas = atlas;
        skillPoint = atlas.region(Sprites.UI_SKILL_POINT);
        grabCursor = atlas.region(Sprites.UI_CURSOR_GRAB);
        doorCursor = atlas.region(Sprites.UI_CURSOR_DOOR);
        lockedDoorCursor = atlas.region(Sprites.UI_CURSOR_DOOR_LOCKED);
        reviveCursor = atlas.region(Sprites.UI_CURSOR_REVIVE);
        campfireCursor = atlas.region(Sprites.UI_CURSOR_CAMPFIRE);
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
     * The cursor of every hero over a door in reach, which holding the button opens.
     */
    public AtlasRegion doorCursor() {
        return doorCursor;
    }

    /**
     * The cursor of every hero over a door in reach that does not open now.
     */
    public AtlasRegion lockedDoorCursor() {
        return lockedDoorCursor;
    }

    /**
     * The cursor of every hero over a grave in reach, which holding the button revives.
     */
    public AtlasRegion reviveCursor() {
        return reviveCursor;
    }

    /**
     * The cursor of every hero over a burning campfire in reach, which holding the button rests at.
     */
    public AtlasRegion campfireCursor() {
        return campfireCursor;
    }

    /**
     * The cursor over an item in the bag that a right click would sell.
     */
    public AtlasRegion sellCursor() {
        return sellCursor;
    }

    /**
     * The cursor {@code hero}'s player aims with.
     */
    public AtlasRegion cursor(HeroDef hero) {
        return atlas.region(hero.cursor());
    }
}
