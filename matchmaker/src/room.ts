import { DurableObject } from "cloudflare:workers";
import { BUDGET } from "./budget";
import { hasTurn, iceServers, STUN, type IceServer, type TurnKey } from "./ice";
import { readMessage, readSignal } from "./signals";

export type Environment = Env & TurnKey;

/** Header with the secret a host made up for its room, which gets it the same code back after losing its connection. */
export const KEY_HEADER = "X-Room-Key";
/** Close codes the game knows, from the range WebSocket leaves to applications. */
export const HOST_LEFT = 4001;
export const TOO_SLOW = 4002;
const BAD_MESSAGE = 1008;

/** Friends that may be connecting to one host at the same time. */
const MAX_GUESTS = 6;
/** TURN credentials one room hands out in all, each to a friend and the host: enough for three friends to come back often. */
export const MAX_CREDENTIALS = 20;
/** Signals that may pass between a guest and the host, both ways together: two descriptions and their candidates. */
const MAX_SIGNALS = 100;
/** Milliseconds a guest may take: once it is connected to the host it needs the matchmaker no more. */
export const GUEST_TIME = 60_000;
/** Milliseconds a code outlives its host's lost connection. */
export const HOST_GRACE = 120_000;

/** What is kept with a guest's socket, which outlives this object's memory. */
type Guest = { id: string; since: number; signals: number };

/**
 * One room code: the host waiting for friends, and the friends connecting to it. Relays their signals until they have
 * a connection of their own; the game itself never passes here. The code works for as long as its host is connected,
 * so a player who was cut off can use it again.
 */
export class Room extends DurableObject<Environment> {
  async fetch(request: Request): Promise<Response> {
    const [, code, role] = new URL(request.url).pathname.split("/");
    return role === "host" ? this.host(code!, request.headers.get(KEY_HEADER) ?? "") : this.join();
  }

  /** Gives the room to the host with `key`; refuses if it belongs to another one. */
  private host(code: string, key: string): Response {
    const { kv } = this.ctx.storage;
    const owner = kv.get<string>("key");
    if (owner !== undefined && !same(owner, key)) return new Response("Taken", { status: 409 });
    kv.put("key", key);
    kv.delete("lost");
    // The same host again, which noticed its connection was gone before Cloudflare did.
    for (const old of this.ctx.getWebSockets("host")) old.close(1000, "Replaced");
    const { 0: client, 1: server } = new WebSocketPair();
    this.ctx.acceptWebSocket(server, ["host"]);
    server.serializeAttachment(null);
    send(server, { type: "room", code });
    return new Response(null, { status: 101, webSocket: client });
  }

  private async join(): Promise<Response> {
    if (!this.hostSocket()) return new Response("No such room", { status: 404 });
    if (this.guests().length >= MAX_GUESTS) return new Response("Too many joining", { status: 503 });
    const servers = await this.servers();
    // It may have left meanwhile, and others may have joined.
    const host = this.hostSocket();
    if (!host) return new Response("No such room", { status: 404 });
    if (this.guests().length >= MAX_GUESTS) return new Response("Too many joining", { status: 503 });
    const guest: Guest = { id: crypto.randomUUID(), since: Date.now(), signals: 0 };
    const { 0: client, 1: server } = new WebSocketPair();
    this.ctx.acceptWebSocket(server, ["guest", guest.id]);
    server.serializeAttachment(guest);
    // Without the alarm a guest that never connects would hold its place for good.
    if ((await this.ctx.storage.getAlarm()) === null) await this.ctx.storage.setAlarm(guest.since + GUEST_TIME);
    send(host, { type: "guest", guest: guest.id, iceServers: servers });
    send(server, { type: "welcome", iceServers: servers });
    return new Response(null, { status: 101, webSocket: client });
  }

  /**
   * The servers for one more guest and the host. Without TURN once this room or the whole matchmaker has given its
   * share, since the owner pays for what goes through it: friends who can connect directly still do.
   */
  private async servers(): Promise<IceServer[]> {
    if (!hasTurn(this.env)) return [STUN];
    const { kv } = this.ctx.storage;
    const given = kv.get<number>("credentials") ?? 0;
    if (given >= MAX_CREDENTIALS) return [STUN];
    // Before waiting for anything, so guests joining at once are all counted.
    kv.put("credentials", given + 1);
    try {
      if (!(await this.env.BUDGET.getByName(BUDGET).take())) return [STUN];
    } catch (error) {
      console.error({ message: "No TURN budget", error: String(error) });
      return [STUN];
    }
    return iceServers(this.env);
  }

  async webSocketMessage(socket: WebSocket, message: string | ArrayBuffer): Promise<void> {
    const read = readMessage(message);
    const signal = readSignal(read?.signal);
    if (!read || !signal) return socket.close(BAD_MESSAGE, "Bad message");
    const guest = guestOf(socket);
    if (guest) {
      const host = this.hostSocket();
      if (host && this.count(socket, guest)) send(host, { type: "signal", guest: guest.id, signal });
      return;
    }
    if (typeof read.guest !== "string") return socket.close(BAD_MESSAGE, "Bad message");
    // None if that guest has just left.
    const to = this.guests().find((other) => guestOf(other)?.id === read.guest);
    if (to && this.count(to, guestOf(to)!)) send(to, { type: "signal", signal });
  }

  async webSocketClose(socket: WebSocket, code: number): Promise<void> {
    socket.close();
    await this.gone(socket, code === 1000);
  }

  async webSocketError(socket: WebSocket): Promise<void> {
    await this.gone(socket, false);
  }

  /** Closes what took too long, and forgets a room whose host did not come back. */
  async alarm(): Promise<void> {
    const now = Date.now();
    let next = Infinity;
    for (const socket of this.guests()) {
      const end = guestOf(socket)!.since + GUEST_TIME;
      if (end <= now) socket.close(TOO_SLOW, "Took too long");
      else next = Math.min(next, end);
    }
    const lost = this.ctx.storage.kv.get<number>("lost");
    if (lost !== undefined) {
      if (lost + HOST_GRACE <= now) return this.end();
      next = Math.min(next, lost + HOST_GRACE);
    }
    if (next < Infinity) await this.ctx.storage.setAlarm(next);
  }

  /** `socket` is closed; `meant` if its player said so rather than vanished. */
  private async gone(socket: WebSocket, meant: boolean): Promise<void> {
    const guest = guestOf(socket);
    const host = this.hostSocket(socket);
    if (guest) {
      if (host) send(host, { type: "left", guest: guest.id });
      return;
    }
    // Replaced by a newer connection of the same host.
    if (host) return;
    if (meant) return this.end();
    this.ctx.storage.kv.put("lost", Date.now());
    await this.ctx.storage.setAlarm(Date.now() + (this.guests().length > 0 ? GUEST_TIME : HOST_GRACE));
  }

  /** Frees the code. */
  private async end(): Promise<void> {
    for (const socket of this.guests()) socket.close(HOST_LEFT, "The host left");
    await this.ctx.storage.deleteAlarm();
    await this.ctx.storage.deleteAll();
  }

  /** Counts one signal of `guest`; false, hanging up on it, once there were too many. */
  private count(socket: WebSocket, guest: Guest): boolean {
    if (guest.signals >= MAX_SIGNALS) {
      socket.close(BAD_MESSAGE, "Too many messages");
      return false;
    }
    socket.serializeAttachment({ ...guest, signals: guest.signals + 1 });
    return true;
  }

  /** The host's open connection, other than `except`. */
  private hostSocket(except?: WebSocket): WebSocket | undefined {
    return this.ctx.getWebSockets("host").find((socket) => socket !== except && socket.readyState === WebSocket.OPEN);
  }

  private guests(): WebSocket[] {
    return this.ctx.getWebSockets("guest").filter((socket) => socket.readyState === WebSocket.OPEN);
  }
}

/** The guest at `socket`, null for the host. */
function guestOf(socket: WebSocket): Guest | null {
  return socket.deserializeAttachment() as Guest | null;
}

function send(socket: WebSocket, message: object): void {
  socket.send(JSON.stringify(message));
}

/** Compares secrets in a time that says nothing of where they differ. */
function same(a: string, b: string): boolean {
  const encoder = new TextEncoder();
  const [left, right] = [encoder.encode(a), encoder.encode(b)];
  return left.byteLength === right.byteLength && crypto.subtle.timingSafeEqual(left, right);
}
