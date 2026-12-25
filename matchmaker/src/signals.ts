/**
 * What two players tell each other to connect: a session description (an SDP offer or answer) or one ICE candidate.
 * Nothing else passes through the matchmaker, so nothing else can: a message is rebuilt from the fields checked here.
 */
export type Signal =
  | { kind: "description"; type: "offer" | "answer"; sdp: string }
  | { kind: "candidate"; sdp: string; mid: string; line: number };

/** Characters of a whole message. The description of a connection without audio or video is about 1,000. */
export const MAX_MESSAGE = 16 * 1024;
const MAX_CANDIDATE = 1024;

/** The signal in `value`, or null if it is not one. */
export function readSignal(value: unknown): Signal | null {
  if (typeof value !== "object" || value === null) return null;
  const { kind, type, sdp, mid, line } = value as Record<string, unknown>;
  if (typeof sdp !== "string" || sdp === "") return null;
  if (kind === "description") return type === "offer" || type === "answer" ? { kind, type, sdp } : null;
  if (kind !== "candidate" || sdp.length > MAX_CANDIDATE) return null;
  if (typeof mid !== "string" || mid.length > 32) return null;
  if (typeof line !== "number" || !Number.isInteger(line) || line < 0 || line > 32) return null;
  return { kind, sdp, mid, line };
}

/** `message` as a JSON object, or null if it is anything else or too long. */
export function readMessage(message: string | ArrayBuffer): Record<string, unknown> | null {
  if (typeof message !== "string" || message.length > MAX_MESSAGE) return null;
  try {
    const value: unknown = JSON.parse(message);
    return typeof value === "object" && value !== null ? (value as Record<string, unknown>) : null;
  } catch {
    return null;
  }
}
