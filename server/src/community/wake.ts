// Asks the push relay to wake a phone. The relay gets the push address, whether it is
// urgent, and nothing else. A failed wake must not fail the delivery, so it is only logged.
export async function wake(env: Env, pushAddress: string, urgent: boolean): Promise<void> {
  if (!env.RELAY_URL) {
    return;
  }
  try {
    const response = await fetch(new URL("/wake", env.RELAY_URL), {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(urgent ? { pushAddress, urgent } : { pushAddress }),
      signal: AbortSignal.timeout(3000),
    });
    if (!response.ok) {
      console.error("push relay refused the wake-up", response.status);
    }
  } catch (error) {
    console.error("push relay unreachable", error instanceof Error ? error.name : "unknown error");
  }
}
