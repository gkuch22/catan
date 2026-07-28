const LOOPBACK_HOSTNAMES = ["localhost", "127.0.0.1", "[::1]", "::1"];

const isLoopback = (hostname: string) =>
  LOOPBACK_HOSTNAMES.includes(hostname.toLowerCase());

export async function redirectToSharedOrigin(): Promise<boolean> {
  const current = window.location;
  if (!isLoopback(current.hostname)) {
    return false;
  }

  try {
    const response = await fetch("/api/lobby/share");
    if (!response.ok) {
      return false;
    }

    const data = (await response.json()) as { host?: string; url?: string };
    if (!data.url) {
      return false;
    }

    const shared = new URL(data.url);
    if (isLoopback(shared.hostname) || shared.port !== current.port) {
      return false;
    }

    const target = new URL(current.href);
    target.hostname = shared.hostname;
    window.location.replace(target.toString());
    return true;
  } catch (error) {
    console.error("unable to resolve the shared lobby address", error);
    return false;
  }
}
