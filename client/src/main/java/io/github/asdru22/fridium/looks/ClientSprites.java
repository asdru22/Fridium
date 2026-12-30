package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.utils.Disposable;

/**
 * Client side: every set of sprites the game screens draw with, loaded once by {@link io.github.asdru22.fridium.Main}
 * from one {@link SpriteAtlas} and handed around as one, so a new set is one more field here and not one more parameter
 * on every constructor between {@code Main} and the system that draws it.
 */
public record ClientSprites(TileSprites tiles, BlockColors blockColors, CharacterSprites characters, InventorySprites inventory,
                            EffectSprites effects, ProjectileSprites projectiles, PropSprites props, UiSprites ui)
    implements Disposable {
    public static ClientSprites load(SpriteAtlas atlas) {
        var tiles = new TileSprites(atlas);
        var characters = new CharacterSprites(atlas);
        return new ClientSprites(tiles, new BlockColors(tiles), characters, new InventorySprites(atlas),
            new EffectSprites(atlas), new ProjectileSprites(), new PropSprites(atlas, characters), new UiSprites(atlas));
    }

    /**
     * Frees what the sets own beyond the atlas; the atlas is disposed by whoever loaded it.
     */
    @Override
    public void dispose() {
        projectiles.dispose();
    }
}
