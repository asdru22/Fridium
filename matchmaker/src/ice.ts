/** A STUN or TURN server, as WebRTC wants it. */
export type IceServer = { urls: string[]; username?: string; credential?: string };

/**
 * The TURN key, kept as Worker secrets. Both missing means no TURN: players whose networks let them connect directly
 * still do.
 */
export type TurnKey = { TURN_KEY_ID?: string; TURN_KEY_API_TOKEN?: string };

/** Tells a player its own public address. Free. */
export const STUN: IceServer = { urls: ["stun:stun.cloudflare.com:3478"] };

/** Seconds TURN credentials last. A relayed game ends when they do, so about as long as anyone plays in one go. */
const TTL = 6 * 60 * 60;
/** Milliseconds to wait for the credentials: players are better off without TURN than waiting for it. */
const TIMEOUT = 3000;

/** Whether there is a TURN key, so credentials can be made. */
export function hasTurn(env: TurnKey): boolean {
  return !!env.TURN_KEY_ID && !!env.TURN_KEY_API_TOKEN;
}

/** The servers two players who are about to connect should use, with TURN credentials of their own if there is a key. */
export async function iceServers(env: TurnKey): Promise<IceServer[]> {
  if (!hasTurn(env)) return [STUN];
  try {
    const response = await fetch(
      `https://rtc.live.cloudflare.com/v1/turn/keys/${env.TURN_KEY_ID}/credentials/generate-ice-servers`,
      {
        method: "POST",
        headers: { Authorization: `Bearer ${env.TURN_KEY_API_TOKEN}`, "Content-Type": "application/json" },
        body: JSON.stringify({ ttl: TTL }),
        signal: AbortSignal.timeout(TIMEOUT),
      },
    );
    if (!response.ok) throw new Error(`TURN answered ${response.status}`);
    const { iceServers } = await response.json<{ iceServers: { urls: string | string[]; username?: string; credential?: string }[] }>();
    return iceServers.map((server) => ({ ...server, urls: [server.urls].flat() }));
  } catch (error) {
    console.error({ message: "No TURN credentials", error: String(error) });
    return [STUN];
  }
}
