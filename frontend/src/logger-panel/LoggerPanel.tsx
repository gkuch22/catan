import type { Client } from "@stomp/stompjs";
import { useEffect, useRef } from "react";
import { useGameLogs } from "../hooks.ts";
import type { GameLogEntry } from "./game_log_entry.ts";
import "./LoggerPanel.css";

interface LoggerPanelProps {
  client: Client | null;
}

const PLAYER_COLOR_CLASS: Record<string, string> = {
  RED: "logger-panel__dot--red",
  GREEN: "logger-panel__dot--green",
  BLUE: "logger-panel__dot--blue",
  YELLOW: "logger-panel__dot--yellow",
};

export default function LoggerPanel({ client }: LoggerPanelProps) {
  const logs = useGameLogs(client);
  const listRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const list = listRef.current;
    if (!list) return;
    list.scrollTop = list.scrollHeight;
  }, [logs.length]);

  if (logs.length === 0) {
    return null;
  }

  return (
    <aside className="logger-panel" aria-label="Game log">
      <div className="logger-panel__title">Logs</div>

      <div className="logger-panel__list" ref={listRef}>
        {logs.map((entry, index) => (
          <LogEntry key={entry.id ?? entry.sequence} entry={entry} isLatest={index === logs.length - 1} />
        ))}
      </div>
    </aside>
  );
}

function LogEntry({ entry, isLatest }: { entry: GameLogEntry; isLatest: boolean }) {
  const colorClass = getPlayerColorClass(entry);

  return (
    <article className={`logger-panel__entry ${isLatest ? "logger-panel__entry--latest" : ""}`}>
      <div className={`logger-panel__dot ${colorClass}`} />
      <div className="logger-panel__body">
        {entry.message}
        <span className="logger-panel__meta">Turn {entry.turnId}</span>
      </div>
    </article>
  );
}

function getPlayerColorClass(entry: GameLogEntry): string {
  const color = entry.playerColor?.toUpperCase() ?? "";
  return PLAYER_COLOR_CLASS[color] ?? "";
}
