import { getAccessToken } from "@/lib/token-storage";
import type { DiscussionComment } from "./discussions";

export interface DiscussionCommentEvent {
  eventId: string;
  eventType: "COMMENT_CREATED" | "COMMENT_MODERATED";
  channelId: number;
  comment: DiscussionComment;
  occurredAt: string;
}

export type RealtimeStatus = "connecting" | "connected" | "disconnected";

const DEFAULT_API_URL = "http://localhost:8080/api/v1";

export function resolveWebSocketUrl(): string {
  const apiUrl = (process.env.NEXT_PUBLIC_API_URL || DEFAULT_API_URL).replace(
    /\/+$/,
    ""
  );
  if (apiUrl.startsWith("/")) {
    if (typeof window !== "undefined") {
      const wsOrigin = window.location.origin.replace(/^http/, "ws");
      return `${wsOrigin}/ws`;
    }
    return "ws://localhost:8080/ws";
  }
  const origin = apiUrl.replace(/\/api\/v1$/, "");
  const wsOrigin = origin.replace(/^http/, "ws");
  return `${wsOrigin}/ws`;
}

function buildStompFrame(
  command: string,
  headers: Record<string, string>,
  body = ""
): string {
  const headerLines = Object.entries(headers).map(([k, v]) => `${k}:${v}`);
  return `${command}\n${headerLines.join("\n")}\n\n${body}\0`;
}

function parseStompFrames(
  raw: string
): { command: string; headers: Record<string, string>; body: string }[] {
  const frames: {
    command: string;
    headers: Record<string, string>;
    body: string;
  }[] = [];

  for (const chunk of raw.split("\0")) {
    const trimmed = chunk.replace(/^\r?\n+/, "");
    if (!trimmed) continue;

    const splitIdx = trimmed.indexOf("\n\n");
    const headerPart = splitIdx >= 0 ? trimmed.slice(0, splitIdx) : trimmed;
    const body = splitIdx >= 0 ? trimmed.slice(splitIdx + 2) : "";
    const lines = headerPart.split(/\r?\n/);
    const command = lines[0]?.trim() ?? "";
    const headers: Record<string, string> = {};

    for (let i = 1; i < lines.length; i++) {
      const colonIdx = lines[i].indexOf(":");
      if (colonIdx > 0) {
        headers[lines[i].slice(0, colonIdx)] = lines[i].slice(colonIdx + 1);
      }
    }

    if (command) {
      frames.push({ command, headers, body });
    }
  }

  return frames;
}

/**
 * Connects to backend STOMP WebSocket `/ws` with Bearer JWT authentication
 * and subscribes to `/topic/channels/{channelId}` (UC15, MANH-07).
 */
export function subscribeChannelRealtime(params: {
  channelId: number;
  onEvent: (event: DiscussionCommentEvent) => void;
  onStatusChange?: (status: RealtimeStatus) => void;
}): () => void {
  const { channelId, onEvent, onStatusChange } = params;
  const token = getAccessToken();
  if (!token || typeof WebSocket === "undefined") {
    onStatusChange?.("disconnected");
    return () => {};
  }

  let closed = false;
  let socket: WebSocket | null = null;
  let reconnectTimer: ReturnType<typeof setTimeout> | null = null;
  const subscriptionId = `sub-channel-${channelId}`;

  function connect() {
    if (closed) return;
    onStatusChange?.("connecting");

    try {
      socket = new WebSocket(resolveWebSocketUrl());
    } catch {
      onStatusChange?.("disconnected");
      return;
    }

    socket.onopen = () => {
      if (closed || !socket) return;
      socket.send(
        buildStompFrame("CONNECT", {
          "accept-version": "1.2,1.1,1.0",
          "heart-beat": "0,0",
          Authorization: `Bearer ${token}`,
        })
      );
    };

    socket.onmessage = (msgEvent) => {
      if (closed || typeof msgEvent.data !== "string") return;
      const frames = parseStompFrames(msgEvent.data);
      for (const frame of frames) {
        if (frame.command === "CONNECTED") {
          onStatusChange?.("connected");
          socket?.send(
            buildStompFrame("SUBSCRIBE", {
              id: subscriptionId,
              destination: `/topic/channels/${channelId}`,
            })
          );
        } else if (frame.command === "MESSAGE" && frame.body) {
          try {
            const payload = JSON.parse(frame.body) as DiscussionCommentEvent;
            if (payload && payload.comment) {
              onEvent(payload);
            }
          } catch {
            // Ignore malformed frames
          }
        }
      }
    };

    socket.onerror = () => {
      onStatusChange?.("disconnected");
    };

    socket.onclose = () => {
      onStatusChange?.("disconnected");
      if (!closed) {
        reconnectTimer = setTimeout(connect, 3000);
      }
    };
  }

  connect();

  return () => {
    closed = true;
    if (reconnectTimer) clearTimeout(reconnectTimer);
    if (socket && socket.readyState === WebSocket.OPEN) {
      try {
        socket.send(buildStompFrame("UNSUBSCRIBE", { id: subscriptionId }));
        socket.send(buildStompFrame("DISCONNECT", {}));
      } catch {
        // Ignore teardown send errors
      }
    }
    try {
      socket?.close();
    } catch {
      // Ignore close errors
    }
  };
}
