import { DurableObject } from "cloudflare:workers";

/** TURN credentials handed out in one day (UTC) to everyone together: more than friends playing need, few to abuse. */
export const MAX_PER_DAY = 300;

type Day = { day: string; given: number };

/**
 * How many TURN credentials the whole matchmaker still gives today, as their traffic is paid by its owner. There is one,
 * named {@link BUDGET}, that every room asks.
 */
export class Budget extends DurableObject {
  /** Takes one set of credentials out of today's; false if none is left. */
  take(): boolean {
    const { kv } = this.ctx.storage;
    const day = new Date().toISOString().slice(0, 10);
    const today = kv.get<Day>("today");
    const given = today?.day === day ? today.given : 0;
    if (given >= MAX_PER_DAY) return false;
    kv.put("today", { day, given: given + 1 });
    return true;
  }
}

export const BUDGET = "all";
