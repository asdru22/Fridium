import { describe, expect, it } from "vitest";
import { ALPHABET, isCode, LENGTH, newCode } from "../src/codes";
import * as entry from "../src/index";
import { network } from "../src/network";
import { MAX_MESSAGE, readMessage, readSignal } from "../src/signals";

describe("codes", () => {
  it("makes codes it accepts, without repeating itself", () => {
    const codes = new Set(Array.from({ length: 500 }, newCode));
    expect(codes.size).toBe(500);
    for (const code of codes) expect(isCode(code)).toBe(true);
  });

  it("uses every character", () => {
    const seen = new Set(Array.from({ length: 1000 }, newCode).join(""));
    expect([...seen].sort().join("")).toBe([...ALPHABET].sort().join(""));
  });

  it("refuses anything else", () => {
    const code = "A".repeat(LENGTH);
    for (const bad of ["", code.slice(1), code + "A", code.toLowerCase(), "0".repeat(LENGTH), code + "\n"])
      expect(isCode(bad)).toBe(false);
  });
});

describe("signals", () => {
  it("keeps only the fields of a signal", () => {
    expect(readSignal({ kind: "description", type: "offer", sdp: "v=0", device: "secret" })).toEqual({
      kind: "description",
      type: "offer",
      sdp: "v=0",
    });
    expect(readSignal({ kind: "candidate", sdp: "candidate:1", mid: "0", line: 0, name: "x" })).toEqual({
      kind: "candidate",
      sdp: "candidate:1",
      mid: "0",
      line: 0,
    });
  });

  it("refuses what is no signal", () => {
    const bad = [
      null, "text", {}, { kind: "chat", sdp: "x" }, { kind: "description", type: "rollback", sdp: "x" },
      { kind: "description", type: "offer", sdp: "" }, { kind: "description", type: "offer", sdp: 3 },
      { kind: "candidate", sdp: "x", mid: "0", line: -1 }, { kind: "candidate", sdp: "x", line: 0 },
      { kind: "candidate", sdp: "x".repeat(2000), mid: "0", line: 0 },
    ];
    for (const value of bad) expect(readSignal(value)).toBeNull();
  });

  it("refuses messages that are too long, binary or no JSON object", () => {
    expect(readMessage('{"a":1}')).toEqual({ a: 1 });
    for (const bad of ["{", "3", "null", new ArrayBuffer(4), JSON.stringify("x".repeat(MAX_MESSAGE))])
      expect(readMessage(bad)).toBeNull();
  });
});

describe("network", () => {
  it("counts a whole IPv6 home as one address", () => {
    expect(network("203.0.113.7")).toBe("203.0.113.7");
    expect(network("2001:db8:1:2:3:4:5:6")).toBe("2001:db8:1:2");
    expect(network("2001:db8:1:2::9")).toBe("2001:db8:1:2");
    expect(network("2001:db8::1")).toBe("2001:db8:0:0");
    expect(network("::1")).toBe("0:0:0:0");
  });
});

describe("the entry module", () => {
  it("exports only what the Workers runtime starts with", () => {
    expect(Object.keys(entry).sort()).toEqual(["Budget", "Room", "default"]);
  });
});
