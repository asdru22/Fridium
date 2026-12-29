# The matchmaker

Friends join a hosted game by its room code. The code means nothing by itself: the two computers must first tell each other how they can be reached, and until they are connected they have no way to. The matchmaker passes those few messages on. It is a small Cloudflare Worker, in `matchmaker/`, with one Durable Object per room code and one that counts the TURN credentials of the day.

Once two computers are connected, the game runs between them directly, encrypted, and the matchmaker is out of it. It never learns names, device ids or anything about the game. Players in the same game can find out each other's IP address: that is how a direct connection works.

Without a matchmaker the game still runs: alone, in playtests, and with a second copy on the same computer. Only room codes need it.

## Putting it online

You need this once. Everything runs from the `matchmaker/` folder and needs [Node.js](https://nodejs.org) 22 or newer.

1. Make a free Cloudflare account at <https://dash.cloudflare.com/sign-up>.
2. Install the tools:

   ```powershell
   npm ci
   ```

3. Sign in. A browser window opens and asks you to allow it:

   ```powershell
   npx wrangler login
   ```

4. Deploy:

   ```powershell
   npm run deploy
   ```

   The first time, it asks you to choose a `workers.dev` name for your account. At the end it prints the address, such as `https://fridium-matchmaker.NAME.workers.dev`. Opened in a browser, that address says "Fridium matchmaker".

5. Put the address into the game: `DEPLOYED` in `shared/src/main/java/io/github/asdru22/fridium/net/rtc/Matchmaker.java`. Then publish a release (see "Releasing" in the README) and give its zip to your friends. To try the address before that, start the game with it:

   ```powershell
   ./gradlew lwjgl3:run "-Dfridium.matchmaker=https://fridium-matchmaker.NAME.workers.dev"
   ```

After a change to the Worker, `npm run deploy` again. Hosts reconnect by themselves and ask for their old code; games going on are not interrupted.

## TURN: for networks that allow no direct connection

Some networks, such as many mobile, school and office ones, let no direct connection through. Without TURN, those players see "Found the game, but could not connect to the host". With it, their traffic goes through Cloudflare, still encrypted from end to end. Players who can connect directly still do.

Cloudflare's TURN is free up to 1,000 GB a month for the whole account, and costs $0.05 per GB after that. Check [the current price](https://developers.cloudflare.com/realtime/turn/) before you turn it on.

1. In the [Cloudflare dashboard](https://dash.cloudflare.com), open Realtime, then TURN, and create a TURN key. It shows an id and an API token, the token only once.
2. Store both as secrets of the Worker. Each command asks for the value; paste it there:

   ```powershell
   npx wrangler secret put TURN_KEY_ID
   ```

   ```powershell
   npx wrangler secret put TURN_KEY_API_TOKEN
   ```

Never put the token in the game, in this repository or in a chat: whoever has it can use TURN at your expense. The Worker uses it to make credentials that last 6 hours, and only those reach players. A room hands them out at most 20 times and the whole matchmaker 300 times a day (`MAX_CREDENTIALS` in `room.ts`, `MAX_PER_DAY` in `budget.ts`), so nobody can collect many at your expense; after that friends still join, but only those who can connect directly.

To see that TURN works, start the game on both computers with `-Dfridium.relay`, which allows only relayed connections. The log then says `Connected as relay to ...`.

To turn TURN off, delete both secrets with `npx wrangler secret delete`.

## Running it on your own computer

```powershell
npm run dev
```

It listens on `http://localhost:8787`. Then start two copies of the game with it, the second on another port so that it cannot find the first one without the code:

```powershell
./gradlew lwjgl3:run "-Dfridium.matchmaker=http://localhost:8787"
```

```powershell
./gradlew lwjgl3:run "-Dfridium.matchmaker=http://localhost:8787" "-Dfridium.port=54556"
```

For TURN there, put `TURN_KEY_ID=...` and `TURN_KEY_API_TOKEN=...` in `matchmaker/.dev.vars`, which git ignores.

`npm test` runs the Worker's tests and `npm run typecheck` checks its types. On the game's side, `RtcJoinTest` makes real connections through a stand-in, `FakeMatchmaker`, so it needs neither the Worker nor the internet.

## Protocol

Both ends are WebSockets that carry one JSON object per message.

- `GET /host`: opens a room. The header `X-Room-Key` is a secret the host made up, 32 to 128 letters, digits, `-` or `_`. `X-Room-Code` is the code it had before, if it lost its connection; it gets that one back if the key is the same.
  - It hears `{"type":"room","code"}`, then for each friend `{"type":"guest","guest","iceServers"}`, `{"type":"signal","guest","signal"}` and `{"type":"left","guest"}`.
  - It sends `{"guest","signal"}`.
- `GET /join/CODE`: reaches the host.
  - It hears `{"type":"welcome","iceServers"}` and `{"type":"signal","signal"}`.
  - It sends `{"signal"}`.

A signal is `{"kind":"description","type":"offer"|"answer","sdp"}` or `{"kind":"candidate","sdp","mid","line"}`. The friend makes the offer. The Worker drops every other field and closes the socket on anything else.

| Answer | Meaning |
| --- | --- |
| HTTP 400 | bad room key |
| HTTP 403 | sent by a web page |
| HTTP 404 | no game has this code |
| HTTP 426 | not a WebSocket |
| HTTP 429 | too many tries from this network |
| HTTP 503 | too many friends connecting to this host at once, or no free code |
| close 4001 | the host left |
| close 4002 | connecting took more than 60 seconds |
| close 1008 | bad message, or too many |

Codes are 5 of 25 characters that are hard to mistake for each other, so there are about 9.8 million. A code works while its host is connected, and for 2 minutes after the host loses its connection. One network may try to join 20 times a minute and host 10 times a minute.

If you change the codes, change `matchmaker/src/codes.ts` and `net/RoomCode` together; `RoomCodeTest` compares them.
