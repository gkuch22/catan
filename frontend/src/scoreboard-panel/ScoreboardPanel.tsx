import type { Client } from "@stomp/stompjs";
import { useScoreboard } from "../hooks.ts";
import { colorStringToColorHex } from "../board/mappings.ts";
import type { Color } from "../board/types.ts";
import type { PlayerGameStat } from "./player_game_stats.ts";
import devCardBackImage from "../assets/dev/card_back.svg";
import knightCardImage from "../assets/dev/knight.svg";
import "./ScoreboardPanel.css";

interface ScoreboardPanelProps {
  client: Client | null;
}

const PLAYER_COLOR_CLASS: Record<string, string> = {
  RED: "scoreboard-panel__color--red",
  GREEN: "scoreboard-panel__color--green",
  BLUE: "scoreboard-panel__color--blue",
  YELLOW: "scoreboard-panel__color--yellow",
};

export default function ScoreboardPanel({ client }: ScoreboardPanelProps) {
  const players = useScoreboard(client);
  const localPlayerId = localStorage.getItem("playerId") ?? "";

  if (players.length === 0) {
    return null;
  }

  return (
    <aside className="scoreboard-panel" aria-label="Player scoreboard">
      <div className="scoreboard-panel__title">Scoreboard</div>

      <div className="scoreboard-panel__list">
        {players.map((player) => (
          <PlayerScore key={player.id} player={player} isOwner={player.id === localPlayerId} />
        ))}
      </div>
    </aside>
  );
}

function PlayerScore({ player, isOwner }: { player: PlayerGameStat; isOwner: boolean }) {
  const points = isOwner && player.victoryPoints > 0
    ? `${player.visiblePoints}(${player.victoryPoints})`
    : player.visiblePoints;
  const roadColorHex = colorStringToColorHex.get(player.color as Color) ?? "#fd6758";
  const rowClassName = [
    "scoreboard-panel__row",
    isOwner ? "scoreboard-panel__row--owner" : "",
    player.currentTurn ? "scoreboard-panel__row--current" : "",
  ].filter(Boolean).join(" ");

  return (
    <article className={rowClassName}>
      <div className={`scoreboard-panel__color ${getPlayerColorClass(player)}`} />

      <div className="scoreboard-panel__name">{player.name}</div>

      <div className="scoreboard-panel__stats">
        <span className="scoreboard-panel__stat" title="Development cards">
          <img className="scoreboard-panel__stat-img" src={devCardBackImage} alt="Development cards" />
          <span className="scoreboard-panel__stat-count">{player.unusedDevCards}</span>
        </span>
        <span className="scoreboard-panel__stat" title="Knights played">
          <img className="scoreboard-panel__stat-img" src={knightCardImage} alt="Knights" />
          <span className="scoreboard-panel__stat-count">{player.usedKnights}</span>
        </span>
        <span className="scoreboard-panel__stat scoreboard-panel__stat--road" title="Longest road">
          <svg className="scoreboard-panel__stat-img" viewBox="0 0 40 40" role="img" aria-label="Longest road">
            <rect
              x="5"
              y="16"
              width="30"
              height="7"
              rx="4"
              fill={roadColorHex}
              stroke="#2b2a2d"
              strokeWidth="1.4"
              transform="rotate(90 20 20)"
            />
          </svg>
          <span className="scoreboard-panel__stat-count">{player.longestRoad}</span>
        </span>
      </div>

      <div className="scoreboard-panel__points">{points}</div>
    </article>
  );
}

function getPlayerColorClass(player: PlayerGameStat): string {
  const color = player.color?.toUpperCase() ?? "";
  return PLAYER_COLOR_CLASS[color] ?? "";
}
