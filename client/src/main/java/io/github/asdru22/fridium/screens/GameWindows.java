package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.audio.SoundBoard;
import io.github.asdru22.fridium.client.CommandLine;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.LevelWatch;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.systems.net.NetSyncSystem;
import io.github.asdru22.fridium.systems.render.hud.CharacterWindow;
import io.github.asdru22.fridium.systems.render.hud.CharacterWindowSystem;
import io.github.asdru22.fridium.systems.render.hud.ConsoleSystem;
import io.github.asdru22.fridium.systems.render.hud.DoorWindow;
import io.github.asdru22.fridium.systems.render.hud.DoorWindowSystem;
import io.github.asdru22.fridium.systems.render.hud.LevelUpPopup;
import io.github.asdru22.fridium.systems.render.hud.LevelUpPopupSystem;
import io.github.asdru22.fridium.systems.render.hud.NpcWindowSystem;
import io.github.asdru22.fridium.systems.render.hud.PropHoverSystem;
import io.github.asdru22.fridium.systems.render.hud.StageSystem;
import io.github.asdru22.fridium.systems.render.hud.window.EnchantChoice;
import io.github.asdru22.fridium.systems.render.hud.window.EnchantWindow;
import io.github.asdru22.fridium.systems.render.hud.window.InventoryTab;
import io.github.asdru22.fridium.systems.render.hud.window.LevelTab;
import io.github.asdru22.fridium.systems.render.hud.window.RaiseChoice;
import io.github.asdru22.fridium.systems.render.hud.window.RaiseWindow;
import io.github.asdru22.fridium.systems.render.hud.window.ResetChoice;
import io.github.asdru22.fridium.systems.render.hud.window.ResetWindow;
import io.github.asdru22.fridium.systems.render.hud.window.SkillsTab;
import io.github.asdru22.fridium.systems.render.hud.window.StatsTab;
import io.github.asdru22.fridium.systems.render.hud.window.TradeGoods;
import io.github.asdru22.fridium.systems.render.hud.window.TradeWindow;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.OptionsPanel;
import io.github.asdru22.fridium.ui.Pointer;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.UiStage;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Every window over the game of a {@link GameScreen}, and which of them has the keys and the mouse: the character
 * window, the host's over a door, an NPC's, the options and the command console. {@link ClientSystems} runs those that
 * are systems, each at its place.
 */
final class GameWindows implements Disposable {
    /**
     * Font pixels left free above and below the options.
     */
    private static final int OPTIONS_MARGIN = 5;
    private final SoundBoard sounds;
    private final OptionsPanel options;
    /**
     * The options on their backdrop.
     */
    private final Table pause;
    /**
     * Holds the windows, which also says when the mouse is theirs.
     */
    private final UiStage stage;
    /**
     * The command being typed.
     */
    private final CommandLine command = new CommandLine();
    /**
     * What an NPC's window shows and asks, one for each kind.
     */
    private final TradeGoods goods;
    private final EnchantChoice enchants;
    private final RaiseChoice raises;
    private final ResetChoice resets;
    /**
     * The level up shown over the game, which takes neither keys nor mouse.
     */
    final LevelUpPopupSystem levelUp;
    /**
     * The character window: inventory, stats and skill tree.
     */
    final CharacterWindowSystem character;
    /**
     * What the mouse is over in the world: nothing while a window is open, which takes the mouse.
     */
    final PropHoverSystem hover;
    /**
     * The host's window over a door that waits for away players.
     */
    final DoorWindowSystem doors;
    final NpcWindowSystem npcs;
    final ConsoleSystem console;
    /**
     * Shows the windows that are open. The last in the list lies on top.
     */
    final StageSystem shown;

    /**
     * The windows of the player of {@code session} and its hero {@code own}. {@code ownEffects} are the effects its
     * hero has now. The console opens only with {@code commands}.
     */
    GameWindows(PixelKit kit, UiSkin skin, ClientSprites sprites, SoundBoard sounds, Controls controls,
                OptionsPanel options, Session session, Viewport viewport, IsoView view, Pointer pointer,
                GamePixels canvas, OwnHero own, Supplier<Optional<EffectIconsComponent>> ownEffects, boolean commands) {
        this.sounds = sounds;
        this.options = options;
        var client = session.client();
        boolean hosting = session.hosting();
        stage = new UiStage(skin, () -> Iso.uiScale(viewport));
        pause = new Table().background(skin.backdrop(Palette.PANEL)).padTop(OPTIONS_MARGIN).padBottom(OPTIONS_MARGIN);
        pause.setTouchable(Touchable.enabled);
        pause.add(options).grow();
        goods = new TradeGoods(client::send);
        enchants = new EnchantChoice(own.items, client::send);
        raises = new RaiseChoice(own.items, client::send);
        resets = new ResetChoice(own.skills, client::send);
        levelUp = new LevelUpPopupSystem(new LevelWatch(own.progress, own.xp));

        // What actors on the stage draw with.
        var onStage = canvas.onStage();
        character = new CharacterWindowSystem(controls, this::keysTaken, List.of(
            new InventoryTab(onStage, skin, controls, client, own.items, own.progress, own.baseStats, own.skills,
                sprites.inventory(), sprites.characters(), sprites.effects(), sprites.ui().coin(),
                sprites.ui().sellCursor(), ownEffects),
            new StatsTab(skin, own::stats),
            new LevelTab(skin, own.progress),
            new SkillsTab(onStage, skin, client, own.skills, own::stats, sprites.ui().skillPoint(),
                sprites.ui()::skill)),
            sounds::play);
        hover = new PropHoverSystem(kit, viewport, pointer, this::anyOpen, view);
        npcs = new NpcWindowSystem(client::send, sounds::play);
        doors = new DoorWindowSystem(controls, client::send, hover::hoveredId,
            () -> !hosting || character.isOpen() || keysTaken() || npcs.isOpen(), sounds::play);
        console = new ConsoleSystem(canvas, controls, command, () -> !commands || options.isOpen() || inGameOpen(),
            line -> {
                var message = new Protocol.Command();
                message.line = line;
                client.send(message);
            });
        shown = new StageSystem(stage)
            // Under every window, where it would hide what the player reads.
            .window(levelUp::showing, new LevelUpPopup(kit, levelUp))
            // Under the character window, so a player can look into the bag, and sell from it, while dealing.
            .window(() -> npcs.shows(NpcWindow.TRADE), new TradeWindow(onStage, skin, controls, npcs, goods,
                own.progress, own.items, sprites.inventory(), own::stats))
            .window(() -> npcs.shows(NpcWindow.ENCHANT), new EnchantWindow(onStage, skin, controls, npcs, enchants,
                own.progress, own.items, sprites.inventory(), own::stats))
            .window(() -> npcs.shows(NpcWindow.RAISE), new RaiseWindow(onStage, skin, controls, npcs, raises,
                own.progress, own.items, sprites.inventory(), own::stats))
            .window(() -> npcs.shows(NpcWindow.RESET), new ResetWindow(skin, npcs, resets))
            .window(character::isOpen, new CharacterWindow(skin, character))
            .window(doors::isOpen, new DoorWindow(skin, doors))
            .window(options::isOpen, pause);
    }

    /**
     * Has the windows of NPCs hear what the server says to them.
     */
    void hearFrom(NetSyncSystem net) {
        net.hear(Protocol.NpcVisit.class, m -> {
                goods.forget();
                enchants.visit(m.npc);
                raises.visit(m.npc);
                resets.visit(m.npc);
                npcs.visit(m);
            })
            .hear(Protocol.StockState.class, goods::sync)
            .hear(Protocol.SmithState.class, raises::sync)
            .hear(Protocol.SkillState.class, m -> resets.skillsChanged())
            .hear(Protocol.InventoryState.class, m -> {
                enchants.inventoryChanged();
                raises.inventoryChanged();
            })
            .hear(Protocol.Denied.class, m -> {
                goods.refused();
                enchants.refused();
                raises.refused();
                npcs.denied(m);
            });
    }

    /**
     * What hears the console's typing, before anything else does.
     */
    InputProcessor typing() {
        return console.typing();
    }

    /**
     * What hears input for every other window.
     */
    InputProcessor input() {
        return stage;
    }

    /**
     * Whether the options or the console have the keys.
     */
    boolean keysTaken() {
        return options.isOpen() || command.isOpen();
    }

    /**
     * Whether the mouse is a window's now, wherever windows are open.
     */
    boolean mouseTaken() {
        return stage.takesMouse() || keysTaken();
    }

    /**
     * Whether any window is open, the console too.
     */
    boolean anyOpen() {
        return inGameOpen() || keysTaken();
    }

    /**
     * Whether a window of the game itself is open: neither the options nor the console.
     */
    private boolean inGameOpen() {
        return character.isOpen() || doors.isOpen() || npcs.isOpen();
    }

    /**
     * The cursor for what the mouse is over in a window, if it has one of its own.
     */
    Optional<AtlasRegion> cursor() {
        return character.cursor();
    }

    /**
     * Steps back: out of the options, then in the window over a door, the character window or an NPC's; with none,
     * opens the options. Nothing while a command is typed, as the console closes by itself, later in the frame, or
     * while the options wait for a key to bind.
     */
    void back() {
        if (command.isOpen() || options.capturing()) return;
        if (options.isOpen()) {
            options.back();
            // Closing has a sound of its own.
            if (options.isOpen()) sounds.play(Sounds.UI_CLICK);
        } else if (!doors.back() && !character.back() && !npcs.back()) options.open();
    }

    /**
     * Whether the player asked to leave the game, in the options.
     */
    boolean leaveAsked() {
        return options.leaveAsked();
    }

    /**
     * The screen shows: the mouse may be anywhere.
     */
    void findMouse() {
        stage.findMouse();
    }

    void resize(int width, int height) {
        stage.resize(width, height);
    }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
