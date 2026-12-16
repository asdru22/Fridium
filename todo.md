- make coins on ground display Coin x<amount>
- make coin pickup range a stat, change stats to basic, skill related, other..
- fix coin texture, put it in 1 continuous sprite
- dont how ability clicks (R-..) when you dont have any ability unlocked
- ctrl + scroll zooms in
- remove text from bars, show only on hover. Add tooltip to hotbar/hud effects: hovering shows "Name (<duration>)\n<description>"
- mob roaming. radius around spawn area. When attacked they can aggro even if character is outside the normal follow range. Aggro timer component and something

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

