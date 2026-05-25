import {Client} from "@stomp/stompjs";
import {useEffect, useRef, useState} from "react";
import SockJS from "sockjs-client";
import type {Board} from "./board/types.ts";
import {DevCard} from "./GeneralTypes.ts";
import type {DevCard as DevCardType} from "./GeneralTypes.ts";


export function useStompClient(): Client | null {
  const [connected, setConnected] = useState(false);
  const clientRef = useRef<Client | null>(null);

  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 5000,
      onConnect: () => setConnected(true),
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
  const [devCards, setDevCards] = useState<DevCards>({
    [DevCard.KNIGHT]: 1,
    [DevCard.VICTORY_POINT]: 1,
    [DevCard.ROAD_BUILDING]: 1,
    [DevCard.MONOPOLY]: 1,
    [DevCard.YEAR_OF_PLENTY]: 1,
  });

  useEffect(() => {
    if (!client) return;

    const playerId = localStorage.getItem('playerId');

    if (!playerId) return;

    const resourcesSubscription = client.subscribe(
        `/topic/player/${playerId}/devcards`,
        (msg) => { setDevCards(JSON.parse(msg.body) as DevCards); }
    );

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

    client.publish({ destination: '/app/init-board' });

    return () => {
      boardSubscription.unsubscribe();
    };
  }, [client]);

  return board;
}




const currentPlayerId = localStorage.getItem("currentPlayer");

export function requestBuildHouse(client: Client | null, row: number, col: number) {
  if (!client) return;

  client.publish({
    destination: '/app/build-house',
    body: JSON.stringify({ row, col, playerId: currentPlayerId }),
  });
}

export function requestUpgradeHouse(client: Client | null, row: number, col: number) {
  if (!client) return;

  client.publish({
    destination: '/app/upgrade-house',
    body: JSON.stringify({ row, col, playerId: currentPlayerId }),
  });
}

export function requestBuildRoad(client: Client | null, row: number, col: number) {
  if (!client) return;

  client.publish({
    destination: '/app/build-road',
    body: JSON.stringify({ row, col, playerId: currentPlayerId }),
  });
}
