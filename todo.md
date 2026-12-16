- options (change keybinds, change display style of attack bar cursor/below character/hidden)
- localization
- effects on your hero arent displayed below the character but on your ur to the top right (remove skill points and inventory text)
- code report/diagnosiss
- when everyone dies/ game is over, display stats such as
  - player with most damage dealt 
  - player with most damage taken 
  - monsters killed total, and below split per player  
  - player with most deaths
  - player that healed the most
  - total coins collected, below split per player. improve ui to avoid bad design wtith names taking up most of the space, and clutter w monsters killed 
  - total xp colleccted, below per player (and level in parenthesis)
  - time alive (from the moment they left the lobby)
- localization and fix caps
- fix health, mana and xp bar
- add a param to load heroes with preset items (preset = true), specified in a dedicated class in launch. In test room dont spawn with all items,maxed out character etc. Already equpped items, items in the inventory, coins, xp, if the ability tree should be unlocked or not...
- add a training dummy in the lobby
- artefacts are activated on key press (shift/ctrl, some of them are aimable towards the mouse, rotate the player toward that direction)

- make coins on ground display Coin x<amount>
- make coin pickup range a stat, change stats to basic, skill related, other..
- fix coin texture, put it in 1 continuous sprite
- dont how ability clicks (R-..) when you dont have any ability unlocked
- ctrl + scroll zooms in
- remove text from bars, show only on hover. Add tooltip to hotbar/hud effects: hovering shows "Name (<duration>)\n<description>"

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

