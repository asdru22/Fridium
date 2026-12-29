package io.github.asdru22.fridium.components.net;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.physics.AirJumps;

/**
 * Client side, on the client's own hero: moves it the moment a key is pressed instead of waiting for the server.
 * {@link io.github.asdru22.fridium.systems.net.PredictionSystem} runs the hero's movement on the inputs sent, and when a
 * snapshot arrives restarts from the server's position and replays the inputs the server has not applied yet.
 * {@link io.github.asdru22.fridium.systems.net.NetSyncSystem} fills the {@code server} fields from the newest snapshot.
 */
public final class PredictionComponent implements Component {
    /**
     * Most inputs kept waiting for the server, about 10 seconds at 60 frames per second; older ones are dropped.
     */
    public static final int MAX_PENDING = 600;

    /**
     * Inputs sent but not yet applied by the server, oldest first.
     */
    public final Array<PendingInput> pending = new Array<>();
    /**
     * Predicted position and velocity, in tiles and tiles per second.
     */
    public final Vector3 pos = new Vector3();
    public final Vector3 vel = new Vector3();
    /**
     * Drawn on top of {@link #pos} and shrunk to zero over a few frames, so a correction from the server slides the
     * hero instead of making it jump.
     */
    public final Vector3 offset = new Vector3();
    /**
     * The hero as the newest snapshot has it.
     */
    public final Vector3 serverPos = new Vector3();
    public final Vector3 serverVel = new Vector3();
    /**
     * How many of {@link #pending} are already in {@link #pos} and {@link #vel}.
     */
    public int applied;
    public FacingComponent.Direction serverFacing = FacingComponent.Direction.DOWN_RIGHT;
    /**
     * The last input seq the server applied in the newest snapshot.
     */
    public int ack;
    /**
     * Seconds the server will still dash the hero after the newest snapshot, 0 when it does not.
     */
    public float serverDashLeft;
    /**
     * Seconds of that dash not yet in {@link #pos}: until they run out, the velocity on the floor is {@link #dashVel},
     * not from input.
     */
    public float dashLeft;
    public final Vector2 dashVel = new Vector2();
    /**
     * Jumps in the air made since the ground, in the newest snapshot.
     */
    public int serverAirJumps;
    /**
     * Those of the prediction: goes with {@link #pos} and {@link #vel}, back to {@link #serverAirJumps} with them.
     */
    public final AirJumps air = new AirJumps();
    /**
     * True when a snapshot arrived since the last prediction step.
     */
    public boolean fresh;
    /**
     * False until the first snapshot gives a position to start from.
     */
    public boolean started;

    /**
     * One frame of input, as sent: its seq, movement direction on the f and g axes, jump and length in seconds.
     */
    public record PendingInput(int seq, float moveF, float moveG, boolean jump, float dt) {
    }
}
