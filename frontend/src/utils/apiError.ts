import { isAxiosError } from "axios";

/**
 * Turns a failed API call into a message a user can act on.
 * The backend answers errors as { status, message, timestamp }.
 */
export function apiErrorMessage(error: unknown, fallback: string): string {
  if (isAxiosError(error)) {
    if (!error.response) {
      return "Could not reach the server. Please try again in a moment.";
    }
    const message = (error.response.data as { message?: unknown } | undefined)?.message;
    if (typeof message === "string" && message.length > 0) {
      return message;
    }
  }
  return fallback;
}
