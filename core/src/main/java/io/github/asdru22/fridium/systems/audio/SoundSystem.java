package io.github.asdru22.fridium.systems.audio;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.audio.SoundBoard;
import io.github.asdru22.fridium.components.audio.SoundComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sounds.SoundRef;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Client side: plays each {@link SoundComponent} as heard by whoever the camera follows, quieter the farther away and
 * from the side of the screen it is on, then despawns it. The loudest go first, as {@link SoundBoard} leaves out what
 * comes too often. With nobody followed, such as before the own hero appears, it listens where it last did. Add it after
 * the systems that spawn sounds and the camera's.
 */
public final class SoundSystem implements GameSystem {
    /**
     * Tiles within which a sound is at full volume, and from which it is not heard: about where the smallest view ends.
     */
    static final float NEAR = 3, FAR = 16;
    /**
     * Game pixels to the side at which a sound is panned the most, and how much that is: never to one ear alone.
     */
    static final float PAN_PIXELS = 120, MAX_PAN = 0.6f;

    private final SoundBoard board;
    private final IsoView view;
    /**
     * Where the player listens from, in tiles; null until the camera first follows someone.
     */
    private Vector3 ear;
    private final List<Heard> heard = new ArrayList<>();
    private final Vector2 screen = new Vector2();

    public SoundSystem(SoundBoard board, IsoView view) {
        this.board = board;
        this.view = view;
    }

    @Override
    public void update(World world, float delta) {
        world.firstWith(CameraTargetComponent.class, TransformComponent.class).ifPresent(t -> {
            if (ear == null) ear = new Vector3();
            ear.set(t.pos);
        });
        world.eachEntity(SoundComponent.class, (e, s) -> {
            if (ear != null) heard.add(hear(s));
            world.despawn(e);
        });
        heard.sort(Comparator.comparingDouble(h -> -h.volume));
        for (var h : heard) board.play(h.sound, h.volume, h.pan);
        heard.clear();
    }

    private Heard hear(SoundComponent s) {
        float volume = MathUtils.clamp((FAR - s.pos().dst(ear)) / (FAR - NEAR), 0, 1);
        view.screenDir(s.pos().x - ear.x, s.pos().y - ear.y, 0, screen);
        return new Heard(s.sound(), volume, MathUtils.clamp(screen.x / PAN_PIXELS, -1, 1) * MAX_PAN);
    }

    private record Heard(SoundRef sound, float volume, float pan) {
    }
}
