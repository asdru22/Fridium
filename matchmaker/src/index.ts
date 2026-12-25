import { isCode, newCode } from "./codes";
import { KEY_HEADER, type Environment } from "./room";

export { Room } from "./room";

/** Header a host asks for its old code with, after losing its connection. */
export const CODE_HEADER = "X-Room-Code";
/** Secrets shorter than this could be guessed. */
const KEY = /^[A-Za-z0-9_-]{32,128}$/;
/** New codes tried before giving up; one is taken about never. */
const TRIES = 5;

/**
 * The matchmaker: lets two copies of Fridium that know the same room code find each other. `/host` opens a room and is
 * told its code, `/join/<code>` reaches its host; both are WebSockets. docs/matchmaker.md has the whole protocol.
 */
export default {
  async fetch(request, env): Promise<Response> {
    const path = new URL(request.url).pathname;
    if (path === "/") return new Response("Fridium matchmaker\n");
    // Only browsers send this. The game is no web page, so a page connecting here is up to something.
    if (request.headers.has("Origin")) return new Response("Not for browsers", { status: 403 });
    if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket")
      return new Response("Expected a WebSocket", { status: 426 });
    if (path === "/host") return host(request, env);
    const code = /^\/join\/([^/]+)$/.exec(path)?.[1];
    return code === undefined ? new Response("Not found", { status: 404 }) : join(code, request, env);
  },
} satisfies ExportedHandler<Environment>;

async function host(request: Request, env: Environment): Promise<Response> {
  const key = request.headers.get(KEY_HEADER) ?? "";
  if (!KEY.test(key)) return new Response("Bad room key", { status: 400 });
  if (await limited(env.HOST_LIMIT, request)) return tooMany();
  const wanted = request.headers.get(CODE_HEADER) ?? "";
  for (let i = 0; i < TRIES; i++) {
    const code = i === 0 && isCode(wanted) ? wanted : newCode();
    const response = await room(env, code, "host", request);
    if (response.status !== 409) return response;
  }
  return new Response("No free code", { status: 503 });
}

async function join(code: string, request: Request, env: Environment): Promise<Response> {
  if (await limited(env.JOIN_LIMIT, request)) return tooMany();
  // Without waking a room for something that cannot be one.
  if (!isCode(code)) return new Response("No such room", { status: 404 });
  return room(env, code, "join", request);
}

function room(env: Environment, code: string, role: "host" | "join", request: Request): Promise<Response> {
  return env.ROOMS.getByName(code).fetch(`https://room/${code}/${role}`, { headers: request.headers });
}

async function limited(limit: RateLimit, request: Request): Promise<boolean> {
  const { success } = await limit.limit({ key: network(request.headers.get("CF-Connecting-IP") ?? "") });
  return !success;
}

/** One home's part of `address`: an IPv6 one is handed out with 2^64 more to change to. */
export function network(address: string): string {
  if (!address.includes(":")) return address;
  const [head = "", tail] = address.split("::");
  const groups = head === "" ? [] : head.split(":");
  if (tail !== undefined) {
    const end = tail === "" ? [] : tail.split(":");
    while (groups.length + end.length < 8) groups.push("0");
    groups.push(...end);
  }
  return groups.slice(0, 4).join(":");
}

function tooMany(): Response {
  return new Response("Too many tries", { status: 429 });
}
