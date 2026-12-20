export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}

const BASE = (import.meta.env.VITE_API_BASE_URL ?? "").replace(/\/$/, "");

/** Thin fetch wrapper. Cookies are always sent: the backend identifies a
 *  passenger by its HttpSession (JSESSIONID), not by a login. */
export async function request<T>(
  path: string,
  init: { method?: string; body?: unknown } = {}
): Promise<T> {
  const hasBody = init.body !== undefined;
  let res: Response;
  try {
    res = await fetch(BASE + path, {
      method: init.method ?? "GET",
      credentials: "include",
      headers: {
        Accept: "application/json",
        ...(hasBody ? { "Content-Type": "application/json" } : {}),
      },
      body: hasBody ? JSON.stringify(init.body) : undefined,
    });
  } catch {
    throw new ApiError(0, "Can't reach the server. Check your connection and that the backend is running.");
  }

  if (!res.ok) {
    let serverMessage = "";
    try {
      const data = await res.json();
      serverMessage = [data?.message, data?.detail, data?.error].find(
        (v) => typeof v === "string" && v.trim()
      ) ?? "";
    } catch {
      /* body was empty or not JSON */
    }
    throw new ApiError(res.status, serverMessage);
  }

  if (res.status === 204) return undefined as T;
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

/** Turns any thrown value into a sentence that tells the person what to do. */
export function friendlyError(err: unknown, fallback: string): string {
  if (!(err instanceof ApiError)) return fallback;
  if (err.status === 0) return err.message;
  if (err.status === 429) return "Railway data quota is temporarily exhausted. Please try again later.";
  if (err.status === 502 || err.status === 503 || err.status === 504) return "The railway service is temporarily unavailable. Please try again later.";
  // Server messages such as "Both train runs cannot be identical" are written
  // for people, so show them when the backend provides them.
  if (err.message && err.status < 500) return err.message;
  if (err.message && err.status >= 500 && err.message !== "Internal Server Error" && err.message.length < 140) return err.message;
  switch (err.status) {
    case 400: return "Some details look wrong. Check the train numbers, dates and stations.";
    case 401: return "Your session has not started yet. Open My journeys once, then try again.";
    case 404: return "We couldn't find that.";
    case 409: return "This action conflicts with the current state. Refresh and try again.";
    default:  return fallback;
  }
}
