import {Client} from "@stomp/stompjs";
import {useEffect, useRef, useState} from "react";
import SockJS from "sockjs-client";
import type {Board} from "./board/types.ts";
import type {DevCard as DevCardType} from "./GeneralTypes.ts";
import {
  GAME_DEV_CARDS,
  GAME_LOG_TOPIC,
  GAME_LOGS,
  GAME_SCOREBOARD,
  GAME_SYNC,
  GAME_USER_QUEUE_URL,
  PLAYER_LOGS_TOPIC_SUFFIX,
} from "./control_pannel/GameConfig.ts";
import { getTurnRequestMetadata, reloadOnTurnDelay } from "./turnSnapshot.ts";
import type { AbstractResponse } from "./control_pannel/messages/responses/abstract_response.ts";
import type { PlayerGameStat } from "./scoreboard-panel/player_game_stats.ts";
import type { GameLogEntry } from "./logger-panel/game_log_entry.ts";


export function useStompClient(): Client | null {
  const [connected, setConnected] = useState(false);
  const clientRef = useRef<Client | null>(null);

  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe(GAME_USER_QUEUE_URL, (msg) => {
          reloadOnTurnDelay(JSON.parse(msg.body) as AbstractResponse)
        });
        const playerId = localStorage.getItem('playerId') ?? '';
        if (playerId) {
          client.publish({
            destination: '/app/init-board',
            body: JSON.stringify({
              playerId,
              ...getTurnRequestMetadata(),
            }),
          });
          client.publish({
            destination: GAME_DEV_CARDS,
            body: JSON.stringify({ playerId }),
          });
          client.publish({
            destination: GAME_SYNC,
            body: JSON.stringify({ playerId }),
          });
        }
        setConnected(true)
      },
      onStompError: (frame) => console.error('STOMP error', frame),
    });
    client.activate();
    clientRef.current = client;
    return () => { client.deactivate(); };
  }, []);

  return connected ? clientRef.current : null;
}

type Resources = Record<string, number>;

export function useResources(client: Client | null): Resources {
  const [resources, setResources] = useState<Resources>({});

  useEffect(() => {
    if (!client) return;

    const playerId = localStorage.getItem('playerId');

    if (!playerId) return;

    const resourcesSubscription = client.subscribe(
        `/topic/player/${playerId}/resources`,
        (msg) => { setResources(JSON.parse(msg.body) as Resources); }
    );

    return () => {
      resourcesSubscription.unsubscribe();
    };
  }, [client]);

  return resources;
}

type DevCards = Partial<Record<DevCardType, number>>;

export function useDevCards(client: Client | null): DevCards {
  const [devCards, setDevCards] = useState<DevCards>({});

  useEffect(() => {
    if (!client) return;

    const playerId = localStorage.getItem('playerId');

    if (!playerId) return;

    const resourcesSubscription = client.subscribe(
        `/topic/player/${playerId}/devcards`,
        (msg) => { setDevCards(JSON.parse(msg.body) as DevCards); }
    );

    client.publish({
      destination: GAME_DEV_CARDS,
      body: JSON.stringify({ playerId }),
    });

    return () => {
      resourcesSubscription.unsubscribe();
    };
  }, [client]);



  return devCards;
}


export function useBoard(client: Client | null): Board | null {
  const [board, setBoard] = useState<Board | null>(null);

  useEffect(() => {
    if (!client) return;

    const boardSubscription = client.subscribe('/topic/board', (msg) => {
      setBoard(JSON.parse(msg.body) as Board);
    });

    client.publish({
      destination: '/app/init-board',
      body: JSON.stringify({
        playerId: localStorage.getItem('playerId') ?? '',
        ...getTurnRequestMetadata(),
      }),
    });

    return () => {
      boardSubscription.unsubscribe();
    };
  }, [client]);

  return board;
}

export function useScoreboard(client: Client | null): PlayerGameStat[] {
  const [players, setPlayers] = useState<PlayerGameStat[]>([]);

  useEffect(() => {
    if (!client) return;

    const playerId = localStorage.getItem('playerId');
    if (!playerId) return;

    const scoreboardSubscription = client.subscribe(
      `/game/scoreboard/${playerId}`,
      (msg) => { setPlayers(JSON.parse(msg.body) as PlayerGameStat[]); }
    );

    client.publish({
      destination: GAME_SCOREBOARD,
      body: JSON.stringify({ playerId }),
    });

    return () => {
      scoreboardSubscription.unsubscribe();
    };
  }, [client]);

  return players;
}

function mergeLogs(current: GameLogEntry[], incoming: GameLogEntry[]): GameLogEntry[] {
  const logsBySequence = new Map<number, GameLogEntry>();
  for (const log of current) {
    logsBySequence.set(log.sequence, log);
  }
  for (const log of incoming) {
    logsBySequence.set(log.sequence, log);
  }

  return Array.from(logsBySequence.values())
    .sort((a, b) => a.sequence - b.sequence)
    .slice(-200);
}

export function useGameLogs(client: Client | null): GameLogEntry[] {
  const [logs, setLogs] = useState<GameLogEntry[]>([]);

  useEffect(() => {
    if (!client) return;

    const playerId = localStorage.getItem('playerId');
    if (!playerId) return;

    const liveSubscription = client.subscribe(
      GAME_LOG_TOPIC,
      (msg) => {
        const entry = JSON.parse(msg.body) as GameLogEntry;
        setLogs((current) => mergeLogs(current, [entry]));
      }
    );

    const historySubscription = client.subscribe(
      `/topic/player/${playerId}${PLAYER_LOGS_TOPIC_SUFFIX}`,
      (msg) => {
        const history = JSON.parse(msg.body) as GameLogEntry[];
        setLogs((current) => mergeLogs(current, history));
      }
    );

    client.publish({
      destination: GAME_LOGS,
      body: JSON.stringify({ playerId }),
    });

    return () => {
      liveSubscription.unsubscribe();
      historySubscription.unsubscribe();
    };
  }, [client]);

  return logs;
}

function getLocalPlayerForCurrentTurn(): string | null {
  const playerId = localStorage.getItem('playerId');
  const currentPlayerId = localStorage.getItem('currentPlayer');

  if (!playerId || playerId !== currentPlayerId) {
    return null;
  }

  return playerId;
}

export function requestBuildHouse(client: Client | null, row: number, col: number) {
  if (!client) return;

  const playerId = getLocalPlayerForCurrentTurn();
  if (!playerId) return;

  const turnMetadata = getTurnRequestMetadata();
  if (!turnMetadata.turnPhase) return;

  client.publish({
    destination: '/app/build-house',
    body: JSON.stringify({ row, col, playerId, ...turnMetadata }),
  });
}

export function requestUpgradeHouse(client: Client | null, row: number, col: number) {
  if (!client) return;

  const playerId = getLocalPlayerForCurrentTurn();
  if (!playerId) return;

  const turnMetadata = getTurnRequestMetadata();
  if (!turnMetadata.turnPhase) return;

  client.publish({
    destination: '/app/upgrade-house',
    body: JSON.stringify({ row, col, playerId, ...turnMetadata }),
  });
}

export function requestBuildRoad(client: Client | null, row: number, col: number) {
  if (!client) return;

  const playerId = getLocalPlayerForCurrentTurn();
  if (!playerId) return;

  const turnMetadata = getTurnRequestMetadata();
  if (!turnMetadata.turnPhase) return;

  client.publish({
    destination: '/app/build-road',
    body: JSON.stringify({ row, col, playerId, ...turnMetadata }),
  });
}
