import { useEffect, useState } from "react";

// The free demo backend sleeps when idle; after this long we tell the user why it is slow
const SLOW_RESPONSE_MS = 5000;

/** True when a request has been running for more than a few seconds. */
export function useSlowRequestHint(isRunning: boolean): boolean {
  const [timerFired, setTimerFired] = useState(false);

  useEffect(() => {
    if (!isRunning) {
      return;
    }
    const timer = setTimeout(() => setTimerFired(true), SLOW_RESPONSE_MS);
    return () => {
      clearTimeout(timer);
      setTimerFired(false);
    };
  }, [isRunning]);

  // Never "slow" once the request has finished, even before the cleanup has run
  return isRunning && timerFired;
}
