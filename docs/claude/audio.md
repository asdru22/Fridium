# Audio

Sound effects, music and their volumes. Client only: the server never plays or sends a sound, clients work every one out from what they already receive.

## Files

- `assets/sounds/<area>/<name>.ogg`, or `<name>_0.ogg`, `<name>_1.ogg`, ... for variants, of which one is picked at random per play. Mono Vorbis (`SoundsTest`): only mono can be panned. Areas: `combat`, `attack`, `projectile`, `ability`, `life`, `movement`, `loot`, `world`, `ui`.
- Task `generateSoundRefs` (`shared/build.gradle`, part of the build) writes `sounds/Sounds`: one `SoundRef` per name, `combat/hit_0` and `_1` = `Sounds.COMBAT_HIT`. Generated, never edit. A `SoundRef` is only a name, so content and server classes may hold one.
- Every effect is synthesized by `tools/make_sounds.py` (numpy, ffmpeg on the PATH), run by hand and never by the build: `python tools/make_sounds.py ui/click combat/hit` writes those, no name writes all. A recipe is a function under `@sound("area/name", variants=2, level=0.5)`, placed before `finish`. The same recipe gives the same file. Fewer variants than before: delete the old `_N` files by hand, and also `name.ogg` when going from one to several.
- Taste settled with the user: a hit on something alive sounds like flesh, on a totem or dummy like a dull knock; no synthesized voices or grunts. Claude cannot hear: after a change send the user the file to judge.
- Music: stereo, not under `sounds/`, one file per `audio/Tune`. `GAME` = `assets/Komiku - Road 4 Fight.ogg` (CC0). `MENU` = `assets/music/menu.ogg`, synthesized by `tools/make_menu_music.py` (by hand, not by the build) from the chords and melody written in it; echoes wrap round, so it loops without a seam. Taste settled with the user: 8-bit like the game's track but calmer; soft harp, strings and flute without a beat were too relaxed. Master a new track to about -14 LUFS, like these.

## Playing one

- From a place in the world: `looks/WorldSound.play(world, sound, pos)`. It spawns a `SoundComponent` entity, so call it outside iteration; `systems/audio/SoundSystem`, late in the client chain, plays it the same frame, quieter and panned by where it is from the followed hero (full volume within 3 tiles, silent past 16), loudest first.
- Of the interface: `UiSkin.play(sound)` in widgets, a `Consumer<SoundRef>` in window systems. Full volume, centred.
- Both end in `audio/SoundBoard`, one in `Main`, so a sound outlasts its screen. It starts one sound at most twice within 60 ms, shifts the pitch at random and mutes while the window has no focus. `Speaker` is what it plays through: `GdxSpeaker` (loads every file at start), or a lambda in tests.
- `audio/PitchSpread`: how far the pitch strays, 0.08 unless listed. A tune or a cue the player must recognise gets 0, a sound repeated all through a fight 0.12.

## Who plays what

| Heard | Where it is decided |
| --- | --- |
| Attack, hurt, death of a hero, enemy or pet | `content/ActorSounds` on its def, required: `creature(attack)`, `hero(attack)`, `OBJECT` for what is not alive, `hurtBy` to change one. `attack` is null when the projectile is heard instead, or it never attacks. Put on the replica as `ActorSoundsComponent` by its `ReplicaVisuals`, played by `NetSyncSystem`. |
| Creatures by look | `systems/net/CreatureSounds`: clients know a creature only by its look, so all that share one must sound alike (`CreatureSoundsTest`). |
| Hit, crit, block, dodge | `systems/net/HitSounds`. |
| Projectile launch and impact | `launched` and `impact` of its `looks/ProjectileLook`. |
| Effect starts | `EffectBuilder.sound`, optional. Heard when the effect starts or is given anew, not when it is made longer. Not for one renewed all the time. Played by `systems/net/StateSounds`, with dash, taunt, and a charge of light starting and getting full. |
| Thing appears or goes (drop, coins, totem, revive, chest) | `arrival()`, `departure()` of its `systems/net/ReplicaVisuals`. What the level holds from the start appears silently. |
| Heal, XP, item and coins taken, refused cast | `NetSyncSystem`, from the message. |
| Jump (in the air too), landing | `systems/audio/MovementSoundSystem`, from `SquishComponent`. |
| Level up | `systems/audio/LevelUpSoundSystem`, once the bar shows it. |
| Door, game over | `GameScreen`, as it hands over to the next screen. |
| Row highlighted or picked, button | `ChoiceList`, `PushButton`: nothing to do in a new screen. |
| Menu keys, menu errors | `MenuStage`: every `key`, and a new `message` as refused. |
| Window opened, closed, tab | `CharacterWindowSystem`, `DoorWindowSystem`, `NpcWindowSystem`, `OptionsPanel` (over a game). |
| Items moved, worn, sold; skill bought | `InventoryTab`, `SkillsTab`, as the player asks: the client checks the same rules as the server. |

Footsteps, ambience and separate lobby or boss music were left out on purpose for now.

## Music

`audio/MusicPlayer`, one in `Main` and updated in its `render`, loops the `Tune` of a `Mood` across screens and fades to the mood's gain: `MENU` for everything outside a game (menus, the room where heroes are picked, summary, editor), `CALM` for levels without a foe, from the lobby on, `FIGHT` where a mob marker's pool holds an enemy that strikes (`Mood.of(level)`: the lobby's dummy does not count). Another tune starts from its beginning once the last one has faded out. `Main.switchTo` sets `MENU`, `Main.play` the level's. It pauses while it cannot be heard. `MusicPlayer.LEVEL` = loudness against the effects.

## Volumes

`Settings.effects` and `Settings.music` (`audio/Volume`, 0 to 100 percent in steps of 10, squared into a gain), set on the options' sound page and saved. The mixer in `Lwjgl3Launcher` (`setAudioConfig`) allows 32 sounds at once.

## Adding a sound

1. Recipe in `tools/make_sounds.py`, run it with the name.
2. Build: the `Sounds` constant exists, or compilation names what is missing.
3. Name it on the kind it belongs to (table above), never with an `if` on id.
4. `PitchSpread` entry if the default does not fit.
5. `./gradlew test --parallel`, then send the file to the user.
