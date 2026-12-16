- make coins on ground display Coin x<amount>
- make coin pickup range a stat, change stats to basic, skill related, other..
- fix coin texture, put it in 1 continuous sprite
- dont show ability clicks (R-.., not enough mana..) when you dont have any ability unlocked
- ctrl + scroll zooms in
- remove text from bars, show only on hover. Add tooltip to hotbar/hud effects: hovering shows "Name (<duration>)\n<description>"
- mob roaming. radius around spawn area. When attacked they can aggro even if character is outside the normal follow range. Aggro timer component and something
  - 2 artefact system (ctrl + shift,reconfigurable. Add the option to make some activations cost mana aswell). Display what they do (artefact description) in tooltip. Reoder inventory so that there is a 3x2 grid (3 rows, 2 columns, and from left to right top to bottom the slots are weapon,helmet, chestplate, boots, artefact1, artefact 2.). Same artefact cant be equipped twice. Display the key to activate each artefact next in the bottom right of their cooldown icons. (new cooldown slot goes to the righ of existing one). Make second artefact slot available at level 5, and update the level section of the menu/inventory to display that as well as other future level up events. Also add cooldowns to @core/src/main/java/io/github/asdru22/fridium/abilities/Abilities.java, and extract the common logic to a new class(es). Ability cooldown will affect both skill tree abilities and artefacts.
- make abilities in a skill tree that have the same input lock a another ability with the same input. Then, make it possible for 2 different branches to rejoin into 1. maybe the optimal design is to add a list of @Archer/Warrior skills as both parents and children.
- squish when the character falls from from 1 tile or more
- stats in inventory dont update as soon as you unqeuip an item

## 11. Hero saves — Opus 5.5

- `HeroSheet.toData()` / `HeroSheet.of(data)`: `HeroSheetData` of ids only (version, hero class, skill points, unlocked
  skill ids, items through `ItemInstance.toData`, level, XP, coins), like network messages. Renamed content breaks old
  saves; the version allows migrating them.
- `server/HeroStore` seam: `load(key)`, `save(key, data)`. Adapters: JSON files in a `saves/` folder, and in memory for
  tests.
- Save at the end of each match, when a player leaves, and every so often; never during a tick.
- `Room`: a player may bring a saved hero, whose class it takes; one hero per class still holds.
- Open: whose disk holds a guest's save. Host's disk: the server stays the authority, but a guest resumes only with the
  same host. Guest's disk: the client sends its sheet on join, so heroes travel between hosts, but a client can edit
  its save. Only the `HeroStore` adapter depends on it.
- Tests: `of(toData())` round trip keeps every part; unknown ids in a save are refused.

