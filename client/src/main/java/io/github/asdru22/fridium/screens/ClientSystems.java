package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.audio.SoundBoard;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.client.LevelWatch;
import io.github.asdru22.fridium.client.RawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.client.SettingsStore;
import io.github.asdru22.fridium.components.render.FlightTarget;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.looks.Collapse;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.HudTooltips;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.systems.animation.AnimationSystem;
import io.github.asdru22.fridium.systems.animation.EffectSparkSystem;
import io.github.asdru22.fridium.systems.animation.SquishSystem;
import io.github.asdru22.fridium.systems.audio.LevelUpSoundSystem;
import io.github.asdru22.fridium.systems.audio.MovementSoundSystem;
import io.github.asdru22.fridium.systems.audio.SoundSystem;
import io.github.asdru22.fridium.systems.camera.CameraSystem;
import io.github.asdru22.fridium.systems.camera.CameraWheelSystem;
import io.github.asdru22.fridium.systems.camera.SpectateSystem;
import io.github.asdru22.fridium.systems.input.AimSystem;
import io.github.asdru22.fridium.systems.input.ClientInputSystem;
import io.github.asdru22.fridium.systems.input.PointerSystem;
import io.github.asdru22.fridium.systems.input.WorldClickSystem;
import io.github.asdru22.fridium.systems.net.LevelSync;
import io.github.asdru22.fridium.systems.net.NetSyncSystem;
import io.github.asdru22.fridium.systems.net.PredictionSystem;
import io.github.asdru22.fridium.systems.render.hud.*;
import io.github.asdru22.fridium.systems.render.world.*;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.Pointer;

import java.util.SplittableRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Every system of a {@link GameScreen}, in the order they run each frame: a new client system goes in at its place
 * here. What must follow a changed tile of the level is told so here too ({@link LevelSync#follow}).
 */
final class ClientSystems implements Disposable {
    private final RenderSystem render;
    private final MinimapSystem minimap;
    private final CursorSystem cursor;

    /**
     * Adds them to {@code world}, to play {@code level}, which the server just sent, as {@code own}, whose windows are
     * {@code windows}. The summary of a game that ends goes to {@code gameOver}, the level the server moves the party
     * to, as JSON, to {@code nextLevel}.
     */
    ClientSystems(World world, Level level, OwnHero own, GameWindows windows, GameClient client, PixelKit kit,
                  ClientSprites sprites, SoundBoard sounds, Controls controls, RawInput raw, Settings settings,
                  SettingsStore store, Viewport viewport, IsoView view, Pointer pointer, GamePixels canvas,
                  Consumer<Protocol.GameSummary> gameOver, Consumer<String> nextLevel) {
        // For what looks a little different every time, such as dust.
        var rng = new SplittableRandom();
        // What players see: some ticks behind level, which is the server's as it last said, for prediction (LevelSync).
        var drawn = level.copy();
        var levels = new LevelSync(level, drawn);
        var tooltips = new HudTooltips();
        var hover = windows.hover;
        BooleanSupplier attackBlocked = () -> windows.mouseTaken() || hover.hovering();
        var net = new NetSyncSystem(client, levels, sprites, rng, own.baseStats, own.skills, own.items, own.progress,
            own.coins, FlightTarget.screen(own.coins.icon, viewport, view), own.xp, gameOver, nextLevel,
            windows.console::reply);
        windows.hearFrom(net);
        world
            .addSystem(net)
            // Reads the mouse once a frame; aiming, hovering and the windows all use it.
            .addSystem(new PointerSystem(viewport, pointer, tooltips))
            .addSystem(new AimSystem(pointer, drawn, view))
            .addSystem(new WorldClickSystem(controls, client, hover::hoveredId, windows::mouseTaken))
            .addSystem(new ClientInputSystem(controls, client, windows::keysTaken, attackBlocked, windows::anyOpen,
                view, own.attack, own::stats, own.skills, () -> windows.mouseTaken() ? -1 : hover.hoveredHeld(), net::body))
            .addSystem(new PredictionSystem(level))
            // After both have placed this frame's heights.
            .addSystem(new SquishSystem(drawn))
            .addSystem(new MovementSoundSystem())
            .addSystem(new AnimationSystem())
            .addSystem(new HitFlashSystem())
            .addSystem(new FlightSystem())
            .addSystem(new EffectSparkSystem(rng))
            .addSystem(new LevelUpSoundSystem(new LevelWatch(own.progress, own.xp)))
            .addSystem(windows.levelUp)
            .addSystem(new SpectateSystem())
            .addSystem(new CameraWheelSystem(viewport, view, raw, settings, () -> store.save(settings),
                () -> windows.mouseTaken() || windows.anyOpen()))
            .addSystem(new CameraSystem(viewport, view, rng))
            .addSystem(new SoundSystem(sounds, view))
            .addSystem(new ProjectilePointingSystem(sprites.projectiles(), view))
            .addSystem(new SwingPreviewSystem(controls, own.items, drawn, attackBlocked))
            .addSystem(new LinkEndsSystem())
            .addSystem(render = new RenderSystem(kit, viewport, drawn, view))
            .addSystem(new ParticleSystem(kit, viewport, drawn, view))
            .addSystem(new SpeckSystem(kit, viewport, view))
            .addSystem(new OverheadBarSystem(kit, viewport, pointer, view))
            .addSystem(new TauntMarkSystem(kit, viewport, view))
            .addSystem(hover)
            .addSystem(new EffectIconSystem(kit, viewport, sprites.effects(), view))
            .addSystem(new DamagePopupSystem(kit, viewport, view))
            .addSystem(new PlayerHudSystem(kit, viewport, own.progress, own.xp, tooltips, () -> settings.barText))
            .addSystem(new EffectHudSystem(kit, viewport, sprites.effects(), tooltips))
            .addSystem(new ArtefactHudSystem(kit, viewport, controls, own.items, own::stats, sprites.inventory(),
                tooltips))
            .addSystem(new CoinHudSystem(kit, viewport, own.progress, own.coins, sprites.ui().coin(),
                windows.character::isOpen))
            .addSystem(new BossBarSystem(kit, viewport, sprites.effects()))
            .addSystem(minimap = new MinimapSystem(canvas, drawn, view, sprites.blockColors(),
                () -> settings.minimap))
            .addSystem(windows.character)
            .addSystem(windows.doors)
            .addSystem(windows.npcs)
            .addSystem(windows.shown)
            .addSystem(new HudTooltipSystem(tooltips, canvas, windows::anyOpen))
            .addSystem(windows.console)
            // Over a window or a thing in reach, the grab cursor shows, unless what is there has its own cursor.
            .addSystem(cursor = new CursorSystem(kit, viewport, view, pointer, sprites.ui().cursor(own.def),
                sprites.ui().grabCursor(), attackBlocked,
                () -> windows.mouseTaken() ? windows.cursor() : hover.heldInReach(), own.attack,
                () -> settings.attackBar));

        var scenery = new LevelScenery(sprites, drawn, render, levels::drawnTick);
        levels.follow((w, change) -> scenery.levelChanged(change.f(), change.g()))
            .follow((w, change) -> minimap.levelChanged())
            .follow((w, change) -> Collapse.show(w, drawn, change, rng));
    }

    @Override
    public void dispose() {
        render.dispose();
        cursor.dispose();
        minimap.dispose();
    }
}
