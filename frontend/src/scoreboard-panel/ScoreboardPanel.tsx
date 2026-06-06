import type { Client } from "@stomp/stompjs";
import { useScoreboard } from "../hooks.ts";
import type { PlayerGameStat } from "./player_game_stats.ts";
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
  const achievements = getAchievements(player);
  const points = isOwner && player.victoryPoints > 0
    ? `${player.visiblePoints}(${player.victoryPoints})`
    : player.visiblePoints;
  const rowClassName = [
    "scoreboard-panel__row",
    isOwner ? "scoreboard-panel__row--owner" : "",
    player.currentTurn ? "scoreboard-panel__row--current" : "",
  ].filter(Boolean).join(" ");

  return (
    <article className={rowClassName}>
      <div className={`scoreboard-panel__color ${getPlayerColorClass(player)}`} />

      <div className="scoreboard-panel__player">
        <div className="scoreboard-panel__name">{player.name}</div>
        <div className="scoreboard-panel__badges">
          <span>{player.unusedDevCards} dev</span>
          <span>{player.usedKnights} knights</span>
          <span>{player.longestRoad} road</span>
          {achievements.map((achievement) => (
            <span key={achievement}>{achievement}</span>
          ))}
        </div>
      </div>

      <div className="scoreboard-panel__points">
        <strong>{points}</strong>
        <span>visible</span>
      </div>
    </article>
  );
}

function getPlayerColorClass(player: PlayerGameStat): string {
  const color = player.color?.toUpperCase() ?? "";
  return PLAYER_COLOR_CLASS[color] ?? "";
}

function getAchievements(player: PlayerGameStat): string[] {
  if (player.achievements?.length) {
    return player.achievements;
  }

  const achievements: string[] = [];
  if (player.hasLongestRoad) achievements.push("Road");
  if (player.hasLargestArmy) achievements.push("Army");
  return achievements;
}
