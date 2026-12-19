// Fixed windows kept in Durable Object storage, so the count survives eviction.
interface Window {
  start: number;
  count: number;
}

// Counts one call in the named window. Returns 0 when it is within the limit,
// otherwise the seconds until the window ends.
export async function countWithin(storage: DurableObjectStorage, name: string, limit: number, windowMs: number): Promise<number> {
  const now = Date.now();
  const key = `window:${name}`;
  const stored = await storage.get<Window>(key);
  // A clock that moved back also starts a new window.
  const current = stored && now >= stored.start && now - stored.start < windowMs ? stored : { start: now, count: 0 };
  current.count += 1;
  await storage.put(key, current);
  // Leaves nothing behind once the window is over, unless a wake-up alarm is already set.
  if ((await storage.getAlarm()) === null) {
    await storage.setAlarm(current.start + windowMs);
  }
  return current.count > limit ? Math.ceil((current.start + windowMs - now) / 1000) : 0;
}
