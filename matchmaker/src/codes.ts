/**
 * Room codes: what a player reads aloud to a friend. No characters that look or sound like another one here (0 and O,
 * 1, I and L, 2 and Z, 5 and S, 8 and B). The game keeps the same alphabet and length in `net/RoomCode`.
 */
export const ALPHABET = "34679ACDEFGHJKMNPQRTUVWXY";
export const LENGTH = 6;

const FORMAT = new RegExp(`^[${ALPHABET}]{${LENGTH}}$`);

export function isCode(text: string): boolean {
  return FORMAT.test(text);
}

/** A new random code, every one as likely as the others. */
export function newCode(): string {
  // Bytes past the last whole multiple of the alphabet would make its first characters likelier.
  const limit = 256 - (256 % ALPHABET.length);
  let code = "";
  while (code.length < LENGTH) {
    for (const byte of crypto.getRandomValues(new Uint8Array(LENGTH * 2))) {
      if (byte < limit && code.length < LENGTH) code += ALPHABET[byte % ALPHABET.length];
    }
  }
  return code;
}
