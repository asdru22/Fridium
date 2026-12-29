package io.github.asdru22.fridium.systems.render.world;

import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.render.ProjectileVisualComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.ProjectileSprites;

/**
 * Client side: turns each projectile's sprite to the frame that points along its {@link ProjectileVisualComponent#along}
 * as seen in the {@link IsoView}, every frame, so projectiles turn with the view, stuck ones too. Add it before
 * {@link RenderSystem}.
 */
public final class ProjectilePointingSystem implements GameSystem {
    private final ProjectileSprites projectiles;
    private final IsoView view;

    public ProjectilePointingSystem(ProjectileSprites projectiles, IsoView view) {
        this.projectiles = projectiles;
        this.view = view;
    }

    @Override
    public void update(World world, float delta) {
        world.each(ProjectileVisualComponent.class, p -> {
            if (!p.along().isZero()) p.sprite().setRegion(projectiles.pointingAlong(p.style(), p.along(), view));
        });
    }
}
