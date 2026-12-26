import { evictDurableObject, runDurableObjectAlarm, runInDurableObject } from "cloudflare:test";
import { env, exports } from "cloudflare:workers";
import { afterEach, describe, expect, it, vi } from "vitest";
import { isCode } from "../src/codes";
import { MAX_PER_DAY } from "../src/budget";
import { GUEST_TIME, HOST_GRACE, HOST_LEFT, MAX_CREDENTIALS, TOO_SLOW, type Room } from "../src/room";

const KEY = "k".repeat(40);
const OFFER = { kind: "description", type: "offer", sdp: "v=0 offer" };
const ANSWER = { kind: "description", type: "answer", sdp: "v=0 answer" };
let nextAddress = 0;

/** One end of a WebSocket, with its messages and close code to wait for. */
class Player {
  private readonly messages: any[] = [];
  private readonly waiting: ((message: any) => void)[] = [];
  readonly closed: Promise<number>;

  constructor(readonly socket: WebSocket) {
    this.closed = new Promise((resolve) => socket.addEventListener("close", (event) => resolve(event.code)));
    socket.addEventListener("message", (event) => {
      const message = JSON.parse(event.data as string);
      const waiter = this.waiting.shift();
      if (waiter) waiter(message);
      else this.messages.push(message);
    });
    socket.accept();
  }

  next(): Promise<any> {
    const message = this.messages.shift();
    return message ? Promise.resolve(message) : new Promise((resolve) => this.waiting.push(resolve));
  }

  send(message: unknown): void {
    this.socket.send(typeof message === "string" ? message : JSON.stringify(message));
  }
}

/** Asks from an address of its own unless told which, so the tests do not share a rate limit. */
function ask(path: string, headers: Record<string, string> = {}): Promise<Response> {
  return exports.default.fetch(`https://matchmaker${path}`, {
    headers: { Upgrade: "websocket", "CF-Connecting-IP": `198.51.100.${nextAddress++}`, ...headers },
  });
}

async function host(headers: Record<string, string> = {}): Promise<{ player: Player; code: string }> {
  const response = await ask("/host", { "X-Room-Key": KEY, ...headers });
  expect(response.status).toBe(101);
  const player = new Player(response.webSocket!);
  const message = await player.next();
  expect(message.type).toBe("room");
  return { player, code: message.code };
}

async function join(code: string): Promise<Player> {
  const response = await ask(`/join/${code}`);
  expect(response.status).toBe(101);
  return new Player(response.webSocket!);
}

function room(code: string): DurableObjectStub<Room> {
  return env.ROOMS.getByName(code);
}

afterEach(() => {
  vi.useRealTimers();
  vi.restoreAllMocks();
});

describe("a room", () => {
  it("relays signals between the host and each guest", async () => {
    const { player: owner, code } = await host();
    expect(isCode(code)).toBe(true);
    const first = await join(code);
    const second = await join(code);
    const servers = (await first.next()).iceServers;
    expect(servers).toEqual([{ urls: ["stun:stun.cloudflare.com:3478"] }]);
    await second.next();
    const [one, two] = [await owner.next(), await owner.next()];
    expect(one).toMatchObject({ type: "guest", iceServers: servers });
    expect(one.guest).not.toBe(two.guest);

    second.send({ signal: OFFER, device: "never relayed" });
    expect(await owner.next()).toEqual({ type: "signal", guest: two.guest, signal: OFFER });
    owner.send({ guest: two.guest, signal: ANSWER });
    expect(await second.next()).toEqual({ type: "signal", signal: ANSWER });

    first.socket.close(1000);
    expect(await owner.next()).toEqual({ type: "left", guest: one.guest });
  });

  it("goes on after being evicted from memory", async () => {
    const { player: owner, code } = await host();
    const guest = await join(code);
    await guest.next();
    const { guest: id } = await owner.next();
    await evictDurableObject(room(code));
    guest.send({ signal: OFFER });
    expect(await owner.next()).toEqual({ type: "signal", guest: id, signal: OFFER });
  });

  it("ends with its host", async () => {
    const { player: owner, code } = await host();
    const guest = await join(code);
    await guest.next();
    owner.socket.close(1000);
    expect(await guest.closed).toBe(HOST_LEFT);
    expect((await ask(`/join/${code}`)).status).toBe(404);
    // Another host may now be given the code.
    expect((await host({ "X-Room-Key": "o".repeat(40), "X-Room-Code": code })).code).toBe(code);
  });

  it("is kept a while for a host that lost its connection, and for nobody else", async () => {
    const { player: owner, code } = await host();
    owner.socket.close(4900);
    await vi.waitFor(async () => expect((await ask(`/join/${code}`)).status).toBe(404));
    expect((await host({ "X-Room-Key": "o".repeat(40), "X-Room-Code": code })).code).not.toBe(code);
    expect((await host({ "X-Room-Code": code })).code).toBe(code);
    await join(code);
  });

  it("is forgotten when its host does not come back", async () => {
    const { player: owner, code } = await host();
    owner.socket.close(4900);
    await vi.waitFor(async () => expect((await ask(`/join/${code}`)).status).toBe(404));
    await runInDurableObject(room(code), (_, state) => {
      state.storage.kv.put("lost", Date.now() - HOST_GRACE);
    });
    expect(await runDurableObjectAlarm(room(code))).toBe(true);
    expect((await host({ "X-Room-Key": "o".repeat(40), "X-Room-Code": code })).code).toBe(code);
  });

  it("hands the code to the newer of two connections of its host", async () => {
    const { player: old, code } = await host();
    const { player: newer } = await host({ "X-Room-Code": code });
    await old.closed;
    await join(code);
    expect((await newer.next()).type).toBe("guest");
  });

  it("hangs up on a guest that takes too long", async () => {
    const { code } = await host();
    const guest = await join(code);
    await runInDurableObject(room(code), (_, state) => {
      const socket = state.getWebSockets("guest")[0]!;
      socket.serializeAttachment({ ...socket.deserializeAttachment(), since: Date.now() - GUEST_TIME });
    });
    expect(await runDurableObjectAlarm(room(code))).toBe(true);
    expect(await guest.closed).toBe(TOO_SLOW);
  });

  it("takes only so many guests at once", async () => {
    const { code } = await host();
    for (let i = 0; i < 6; i++) await join(code);
    expect((await ask(`/join/${code}`)).status).toBe(503);
  });

  it("takes only so many guests that come at the same moment", async () => {
    const { code } = await host();
    const answers = await Promise.all(Array.from({ length: 12 }, () => ask(`/join/${code}`)));
    for (const { webSocket } of answers) webSocket?.accept();
    expect(answers.filter(({ status }) => status === 101)).toHaveLength(6);
  });

  it("hangs up on a guest that sends anything but signals, or too many", async () => {
    const { code } = await host();
    const chatty = await join(code);
    chatty.send({ chat: "hello" });
    expect(await chatty.closed).toBe(1008);
    const flood = await join(code);
    for (let i = 0; i < 101; i++) flood.send({ signal: OFFER });
    expect(await flood.closed).toBe(1008);
  });
});

describe("the door", () => {
  it("turns away what is no copy of the game", async () => {
    expect((await ask("/host", { "X-Room-Key": "short" })).status).toBe(400);
    expect((await ask("/host", { "X-Room-Key": KEY, Origin: "https://example.com" })).status).toBe(403);
    expect((await ask("/host", { "X-Room-Key": KEY, Upgrade: "" })).status).toBe(426);
    expect((await ask("/elsewhere")).status).toBe(404);
    expect((await ask("/join/nonsense")).status).toBe(404);
    expect((await ask("/join/AAAAAA")).status).toBe(404);
  });

  it("stops someone guessing codes", async () => {
    const statuses = [];
    for (let i = 0; i < 40; i++)
      statuses.push((await ask("/join/AAAAAA", { "CF-Connecting-IP": `2001:db8:1:2::${i}` })).status);
    expect(statuses[0]).toBe(404);
    expect(statuses.at(-1)).toBe(429);
  });
});

describe("TURN", () => {
  const TURN = { urls: ["turn:turn.cloudflare.com:3478?transport=udp"], username: "u", credential: "c" };

  /** Gives the room a TURN key, and a Cloudflare that answers with credentials. */
  async function withKey(code: string): Promise<void> {
    vi.spyOn(globalThis, "fetch").mockImplementation(async () => Response.json({ iceServers: [TURN] }, { status: 201 }));
    await runInDurableObject(room(code), (instance) => {
      const keyed = { ...env, TURN_KEY_ID: "id", TURN_KEY_API_TOKEN: "secret" };
      Object.defineProperty(instance, "env", { value: keyed, configurable: true });
    });
  }

  /** What a guest who joins and leaves is given. */
  async function given(code: string): Promise<any[]> {
    const guest = await join(code);
    const { iceServers } = await guest.next();
    guest.socket.close(1000);
    await vi.waitFor(() =>
      runInDurableObject(room(code), (_, state) => {
        expect(state.getWebSockets("guest").filter((socket) => socket.readyState === WebSocket.OPEN)).toHaveLength(0);
      }),
    );
    return iceServers;
  }

  it("is given only so often by one room, which still lets friends in", async () => {
    const { code } = await host();
    await withKey(code);
    for (let i = 0; i < MAX_CREDENTIALS; i++) expect(await given(code)).toEqual([TURN]);
    expect(await given(code)).toEqual([{ urls: ["stun:stun.cloudflare.com:3478"] }]);
  });

  it("is given only so often in a day", async () => {
    const budget = env.BUDGET.getByName("a test's own");
    for (let i = 0; i < MAX_PER_DAY; i++) expect(await budget.take()).toBe(true);
    expect(await budget.take()).toBe(false);
    await runInDurableObject(budget, (_, state) => {
      state.storage.kv.put("today", { day: "2020-01-01", given: MAX_PER_DAY });
    });
    expect(await budget.take()).toBe(true);
  });

  it("is offered with credentials of its own when there is a key", async () => {
    const turn = { urls: "turn:turn.cloudflare.com:3478?transport=udp", username: "u", credential: "c" };
    const fetched = vi.spyOn(globalThis, "fetch").mockResolvedValue(Response.json({ iceServers: [turn] }, { status: 201 }));
    const { iceServers } = await import("../src/ice");
    expect(await iceServers({ TURN_KEY_ID: "id", TURN_KEY_API_TOKEN: "secret" })).toEqual([{ ...turn, urls: [turn.urls] }]);
    expect(String(fetched.mock.calls[0]![0])).toContain("/keys/id/");
  });

  it("is left out when Cloudflare does not answer", async () => {
    vi.spyOn(console, "error").mockImplementation(() => {});
    vi.spyOn(globalThis, "fetch").mockRejectedValue(new Error("down"));
    const { iceServers, STUN } = await import("../src/ice");
    expect(await iceServers({ TURN_KEY_ID: "id", TURN_KEY_API_TOKEN: "secret" })).toEqual([STUN]);
  });
});
