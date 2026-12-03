const MAX_REQUEST_BODY_BYTES = 50000;

const SERVICES = {
  tmdb: {
    origin: "https://api.themoviedb.org",
    keyQueryParameter: "api_key",
    keySecretName: "TMDB_API_KEY",
    allowedMethods: ["GET", "POST", "DELETE"],
    allowedPathPatterns: [
      /^\/3\/authentication(\/.*)?$/,
      /^\/3\/account(\/.*)?$/,
      /^\/3\/movie\/[\w-]+$/,
      /^\/3\/tv\/[\w-]+(\/.*)?$/,
      /^\/3\/person\/\d+$/,
      /^\/3\/discover\/(movie|tv)$/,
      /^\/3\/search\/multi$/,
    ],
  },
  news: {
    origin: "https://newsapi.org",
    keyQueryParameter: "apiKey",
    keySecretName: "NEWS_API_KEY",
    allowedMethods: ["GET"],
    allowedPathPatterns: [/^\/v2\/(top-headlines|everything)$/],
  },
  guardian: {
    origin: "https://content.guardianapis.com",
    keyQueryParameter: "api-key",
    keySecretName: "GUARDIAN_API_KEY",
    allowedMethods: ["GET"],
    allowedPathPatterns: [/^\/.+$/],
  },
  gemini: {
    origin: "https://generativelanguage.googleapis.com",
    keyQueryParameter: "key",
    keySecretName: "GEMINI_API_KEY",
    allowedMethods: ["POST"],
    allowedPathPatterns: [/^\/v1beta\/models\/gemini-[\w.-]+:generateContent$/],
  },
};

function jsonError(status, message) {
  return new Response(JSON.stringify({ error: message }), {
    status,
    headers: { "content-type": "application/json" },
  });
}

export default {
  async fetch(request, env) {
    const incomingUrl = new URL(request.url);
    if (incomingUrl.pathname === "/health") {
      return new Response(JSON.stringify({ status: "ok" }), {
        headers: { "content-type": "application/json", "cache-control": "no-store" },
      });
    }
    const [, serviceName, ...remainingSegments] = incomingUrl.pathname.split("/");
    const service = SERVICES[serviceName];
    if (!service) {
      return jsonError(404, "Unknown service");
    }
    if (!service.allowedMethods.includes(request.method)) {
      return jsonError(405, "Method not allowed");
    }

    const upstreamPath = "/" + remainingSegments.join("/");
    const isPathAllowed = service.allowedPathPatterns.some((pattern) => pattern.test(upstreamPath));
    if (!isPathAllowed) {
      return jsonError(403, "Path not allowed");
    }

    const declaredBodyBytes = Number(request.headers.get("content-length") || 0);
    if (declaredBodyBytes > MAX_REQUEST_BODY_BYTES) {
      return jsonError(413, "Request too large");
    }

    const apiKey = env[service.keySecretName];
    if (!apiKey) {
      return jsonError(500, "Service key is not configured");
    }

    const upstreamUrl = new URL(service.origin + upstreamPath);
    incomingUrl.searchParams.forEach((value, name) => upstreamUrl.searchParams.set(name, value));
    upstreamUrl.searchParams.set(service.keyQueryParameter, apiKey);

    const upstreamHeaders = new Headers();
    const contentType = request.headers.get("content-type");
    if (contentType) {
      upstreamHeaders.set("content-type", contentType);
    }
    upstreamHeaders.set("user-agent", request.headers.get("user-agent") || "api-proxy");
    const acceptLanguage = request.headers.get("accept-language");
    if (acceptLanguage) {
      upstreamHeaders.set("accept-language", acceptLanguage);
    }

    return fetch(upstreamUrl.toString(), {
      method: request.method,
      headers: upstreamHeaders,
      body: request.method === "GET" ? undefined : request.body,
    });
  },
};
