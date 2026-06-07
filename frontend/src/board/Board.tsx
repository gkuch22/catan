import {useEffect, useRef, useState} from 'react';
import type {PointerEvent, TouchEvent} from 'react';
import "./Board.css";
import {
  colorToBigHouseImage, colorStringToColorHex,
  colorToSmallHouseImage,
  diceNumberToDotCount,
  PORT_CONFIGS, portTypeToPortImage,
  resourceToImage,
  VERTEX_ROW_COUNTS
} from "./mappings.ts";
import {
  buildGeometry,
  getBoardOutlinePoints,
  getEdgePixelMidpoint,
  getEdgeRenderAngle,
  getHexPixelCenter,
  getPopupOffset,
  getVertexPixelX,
  getVertexPixelY,
  computeR,
  useElementSize
} from "./geometry.ts";
import {
  requestBuildHouse,
  requestBuildRoad,
  requestUpgradeHouse,
  useBoard, useScoreboard
} from "../hooks.ts";
import {
  EVENT_TOPIC_URL,
  GAME_SYNC,
  GAME_KNIGHT_MOVE_ROBBER,
  GAME_TOPIC_URL,
  KNIGHT_MOVE_ROBBER_TOPIC_URL,
  KNIGHT_TAKE_RESOURCE_TOPIC_SUFFIX,
  PLAYER_SYNC_TOPIC_SUFFIX
} from "../control_pannel/GameConfig.ts";
import {KnightMoveRobberRequest} from "../dev-panel/messages/requests/KnightMoveRobberRequest.ts";

import type {Client} from "@stomp/stompjs";
import BoardDefs from "./BoardDefs.tsx";
import type {TurnPhase} from "../GeneralTypes.ts";
import type {Color, Resource} from "./types.ts";
import {EventType} from "../control_pannel/messages/responses/EventType.ts";
import { applyTurnSnapshot, getTurnRequestMetadata } from "../turnSnapshot.ts";
import type { GameSyncResponse } from "../control_pannel/messages/responses/GameSyncResponse.ts";
import {resourceToResourceCardImage} from "./mappings.ts";

import bridgeImg from '../assets/port/bridge.png';

type PriceItem = {
  resource: Exclude<Resource, "DESERT">;
  count: number;
};

const ROAD_PRICE: PriceItem[] = [
  { resource: "WOOD", count: 1 },
  { resource: "BRICK", count: 1 },
];

const HOUSE_PRICE: PriceItem[] = [
  { resource: "WOOD", count: 1 },
  { resource: "BRICK", count: 1 },
  { resource: "SHEEP", count: 1 },
  { resource: "WHEAT", count: 1 },
];

const UPGRADE_PRICE: PriceItem[] = [
  { resource: "WHEAT", count: 2 },
  { resource: "STONE", count: 3 },
];

function stopBoardGesture(event: PointerEvent<SVGElement> | TouchEvent<SVGElement>) {
  event.stopPropagation();
}

interface BoardProps {
  client: Client | null;
}

export default function Board({ client }: BoardProps) {
  const boardRef = useRef<HTMLDivElement | null>(null);
  const suppressNextBoardClickRef = useRef(false);
  const pointersRef = useRef(new Map<number, { x: number; y: number }>());
  const gestureRef = useRef<{
    pointerCount: number;
    startPointers: { x: number; y: number }[];
    startScale: number;
    startTranslation: { x: number; y: number };
    dragging: boolean;
  } | null>(null);
  const boardSize = useElementSize(boardRef);
  const board = useBoard(client);
  const R = computeR(boardSize.width, boardSize.height) * 0.92;
  const [mapValue, setMapValue] = useState({
    scale: 1,
    translation: { x: 0, y: 0 },
  });
  const [pendingVertex, setPendingVertex] = useState<{ row: number; col: number } | null>(null);
  const [pendingEdge, setPendingEdge] = useState<{ row: number; col: number } | null>(null);
  const [knightMoveRobberActive, setKnightMoveRobberActive] = useState(false);
  const [hoveredPriceButton, setHoveredPriceButton] = useState<string | null>(null);

  const players = useScoreboard(client);
  const localPlayerId = localStorage.getItem("playerId") ?? "";
  const isMyTurn = players.some(p => p.id === localPlayerId && p.currentTurn);
  const canUseBuildControls = isMyTurn && !knightMoveRobberActive;
  const myColor = players.find(p => p.id === localPlayerId)?.color as Color;

  const updateGestureStart = () => {
    gestureRef.current = {
      pointerCount: pointersRef.current.size,
      startPointers: Array.from(pointersRef.current.values()),
      startScale: mapValue.scale,
      startTranslation: mapValue.translation,
      dragging: false,
    };
  };

  const distance = (a: { x: number; y: number }, b: { x: number; y: number }) =>
    Math.hypot(a.x - b.x, a.y - b.y);

  const midpoint = (a: { x: number; y: number }, b: { x: number; y: number }) => ({
    x: (a.x + b.x) / 2,
    y: (a.y + b.y) / 2,
  });

  const zoomBy = (delta: number) => {
    setMapValue((current) => ({
      ...current,
      scale: Math.min(2.7, Math.max(0.72, current.scale + delta)),
    }));
  };

  const handlePanZoomPointerDown = (event: PointerEvent<HTMLDivElement>) => {
    pointersRef.current.set(event.pointerId, { x: event.clientX, y: event.clientY });
    event.currentTarget.setPointerCapture(event.pointerId);
    updateGestureStart();
  };

  const handlePanZoomPointerMove = (event: PointerEvent<HTMLDivElement>) => {
    if (!pointersRef.current.has(event.pointerId)) {
      return;
    }

    pointersRef.current.set(event.pointerId, { x: event.clientX, y: event.clientY });
    const gesture = gestureRef.current;
    if (!gesture) {
      return;
    }

    const pointers = Array.from(pointersRef.current.values());
    if (pointers.length >= 2 && gesture.startPointers.length >= 2) {
      const startMidpoint = midpoint(gesture.startPointers[0], gesture.startPointers[1]);
      const currentMidpoint = midpoint(pointers[0], pointers[1]);
      const startDistance = Math.max(1, distance(gesture.startPointers[0], gesture.startPointers[1]));
      const currentDistance = distance(pointers[0], pointers[1]);
      const nextScale = Math.min(2.7, Math.max(0.72, gesture.startScale * (currentDistance / startDistance)));

      gesture.dragging = true;
      setMapValue({
        scale: nextScale,
        translation: {
          x: gesture.startTranslation.x + currentMidpoint.x - startMidpoint.x,
          y: gesture.startTranslation.y + currentMidpoint.y - startMidpoint.y,
        },
      });
      return;
    }

    if (pointers.length === 1 && gesture.startPointers.length === 1) {
      const dx = pointers[0].x - gesture.startPointers[0].x;
      const dy = pointers[0].y - gesture.startPointers[0].y;
      if (Math.abs(dx) > 2 || Math.abs(dy) > 2) {
        gesture.dragging = true;
      }

      setMapValue({
        scale: gesture.startScale,
        translation: {
          x: gesture.startTranslation.x + dx,
          y: gesture.startTranslation.y + dy,
        },
      });
    }
  };

  const handlePanZoomPointerEnd = (event: PointerEvent<HTMLDivElement>) => {
    if (gestureRef.current?.dragging) {
      suppressNextBoardClickRef.current = true;
    }
    pointersRef.current.delete(event.pointerId);
    if (pointersRef.current.size === 0) {
      gestureRef.current = null;
      return;
    }
    updateGestureStart();
  };

  useEffect(() => {
    if (!client) return;

    const subscription = client.subscribe(KNIGHT_MOVE_ROBBER_TOPIC_URL, (msg) => {
      const event = JSON.parse(msg.body) as { currentPlayerId?: string; currentTurnId?: number; turnPhase?: string };
      const playerId = localStorage.getItem("playerId") ?? "";

      if (event.currentPlayerId !== playerId) {
        return;
      }

      applyTurnSnapshot(event);

      setPendingVertex(null);
      setPendingEdge(null);
      setHoveredPriceButton(null);
      setKnightMoveRobberActive(true);
    });

    return () => {
      subscription.unsubscribe();
    };
  }, [client]);

  useEffect(() => {
    if (!client) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    if (!playerId) return;

    const subscription = client.subscribe(`/topic/player/${playerId}${KNIGHT_TAKE_RESOURCE_TOPIC_SUFFIX}`, () => {
      setKnightMoveRobberActive(false);
    });

    return () => {
      subscription.unsubscribe();
    };
  }, [client]);

  useEffect(() => {
    if (!client) return;

    const playerId = localStorage.getItem("playerId") ?? "";
    if (!playerId) return;

    const subscription = client.subscribe(`/topic/player/${playerId}${PLAYER_SYNC_TOPIC_SUFFIX}`, (msg) => {
      const event = JSON.parse(msg.body) as GameSyncResponse;
      if (!applyTurnSnapshot(event)) return;

      const shouldMoveRobber = event.turnPhase === "KNIGHT_MOVE_ROBBER_ACTION" && event.currentPlayerId === playerId;
      if (shouldMoveRobber) {
        setPendingVertex(null);
        setPendingEdge(null);
        setHoveredPriceButton(null);
      }
      setKnightMoveRobberActive(shouldMoveRobber);
    });

    client.publish({
      destination: GAME_SYNC,
      body: JSON.stringify({ playerId }),
    });

    return () => {
      subscription.unsubscribe();
    };
  }, [client]);

  useEffect(() => {
    if (!client) return;

    const handleLifecycleMessage = (msg: { body: string }) => {
      const event = JSON.parse(msg.body) as { type?: string; turnPhase?: TurnPhase };

      if (event.type === EventType.TURN_ADVANCED) {
        setKnightMoveRobberActive(false);
        return;
      }

      if (event.type === EventType.TIMER_STARTED && event.turnPhase !== "KNIGHT_MOVE_ROBBER_ACTION") {
        setKnightMoveRobberActive(false);
      }
    };

    const eventSubscription = client.subscribe(EVENT_TOPIC_URL, handleLifecycleMessage);
    const gameSubscription = client.subscribe(GAME_TOPIC_URL, handleLifecycleMessage);

    return () => {
      eventSubscription.unsubscribe();
      gameSubscription.unsubscribe();
    };
  }, [client]);

  if (!board) {
    return (
        <div ref={boardRef} style={{ minHeight: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center', background: '#1a3a5c' }}>
          <span style={{ color: 'white', fontFamily: 'sans-serif', fontSize: 20 }}>Connecting...</span>
        </div>
    );
  }

  const { HEX_W, HEX_H, HEX_DX, HEX_DY, SVG_W, SVG_H, TX, TY } = buildGeometry(R, boardSize.width, boardSize.height);
  const { vertexMatrix, edgeMatrix, hexMatrix } = board;

  const outlinePoints = getBoardOutlinePoints(HEX_DX, HEX_DY, R);
  const renderPricePopover = (x: number, y: number, price: PriceItem[], key: string) => {
    if (hoveredPriceButton !== key) return null;

    const iconW = R * 0.18;
    const iconH = R * 0.24;
    const gap = R * 0.035;
    const pad = R * 0.08;
    const expandedPrice = price.flatMap((item) => Array.from({ length: item.count }, () => item.resource));
    const width = expandedPrice.length * iconW + Math.max(0, expandedPrice.length - 1) * gap + pad * 2;
    const height = iconH + pad * 2;
    const startX = x - width / 2 + pad;
    const startY = y - height / 2 + pad;

    return (
      <g style={{ pointerEvents: 'none' }}>
        <rect
          x={x - width / 2}
          y={y - height / 2}
          width={width}
          height={height}
          rx={R * 0.06}
          fill="#fffbf1"
          opacity={0.98}
          stroke="rgba(95, 50, 28, 0.24)"
          strokeWidth={Math.max(1, R * 0.012)}
        />
        {expandedPrice.map((resource, index) => {
          const itemX = startX + index * (iconW + gap);
          const itemY = startY;

          return (
            <g key={`${key}-${resource}-${index}`}>
              <image
                href={resourceToResourceCardImage.get(resource)}
                x={itemX}
                y={itemY}
                width={iconW}
                height={iconH}
                preserveAspectRatio="xMidYMid slice"
              />
            </g>
          );
        })}
      </g>
    );
  };

  const boardSvg = (
    <svg
              width={SVG_W}
              height={SVG_H}
              onClick={(e) => {
                if (suppressNextBoardClickRef.current) {
                  suppressNextBoardClickRef.current = false;
                  return;
                }
                if (e.defaultPrevented) return;
                setPendingVertex(null);
                setPendingEdge(null);
              }}>
            <BoardDefs R={R} />

          <g transform={`translate(${TX}, ${TY})`}>
            <polygon
                points={outlinePoints}
                fill="#346599"
                stroke="#346599"
                strokeWidth={R * 0.68}
                filter="url(#waves)"
            />
            <polygon
                points={outlinePoints}
                fill="#a8d8ea"
                stroke="#a8d8ea"
                strokeWidth={R * 0.40}
                filter="url(#waves)"
            />
            <polygon
                points={outlinePoints}
                fill="#f5d793"
                stroke="#f5d793"
                strokeWidth={R * 0.16}
                filter="url(#island)"
            />

            {hexMatrix.flatMap((hexRow, row) =>
                hexRow.map((hex, col) => {
                  const { cx, cy } = getHexPixelCenter(HEX_DX, HEX_DY, hexRow.length, row, col);
                  const image = resourceToImage.get(hex.resource);
                  const diceNumber = hex.diceNumber;
                  const dotCount = diceNumberToDotCount.get(diceNumber) ?? 0;
                  const hasRobber = hex.robber != null;
                  const canPlaceRobberHere = knightMoveRobberActive && !hasRobber;
                  const hitAreaPoints = [
                    `${cx},${cy - HEX_H / 2}`,
                    `${cx + HEX_W / 2},${cy - HEX_H / 4}`,
                    `${cx + HEX_W / 2},${cy + HEX_H / 4}`,
                    `${cx},${cy + HEX_H / 2}`,
                    `${cx - HEX_W / 2},${cy + HEX_H / 4}`,
                    `${cx - HEX_W / 2},${cy - HEX_H / 4}`,
                  ].join(' ');

                  return (
                      <g
                          key={`hex-${row}-${col}`}
                          style={{ cursor: canPlaceRobberHere ? 'pointer' : 'default' }}
                          onClick={(e) => {
                            if (e.defaultPrevented) return;
                            if (!knightMoveRobberActive || hasRobber || !client) return;

                            e.stopPropagation();
                            const playerId = localStorage.getItem("playerId") ?? "";
                            const { turnId, turnPhase } = getTurnRequestMetadata();
                            if (!turnPhase) return;

                            client.publish({
                              destination: GAME_KNIGHT_MOVE_ROBBER,
                              body: JSON.stringify(new KnightMoveRobberRequest(playerId, turnId, turnPhase as TurnPhase, row, col)),
                            });
                            setKnightMoveRobberActive(false);
                          }}
                      >
                        {canPlaceRobberHere && (
                            <polygon
                                points={hitAreaPoints}
                                fill="transparent"
                                onPointerDown={stopBoardGesture}
                                onTouchStart={stopBoardGesture}
                                style={{ pointerEvents: 'all' }}
                            />
                        )}
                        <image
                            href={image}
                            x={cx - HEX_W / 2}
                            y={cy - HEX_H / 2}
                            width={HEX_W}
                            height={HEX_H}
                            style={{ pointerEvents: 'none', userSelect: 'none' }}
                        />

                        {hex.resource !== "DESERT" &&
                            (
                            <>
                              <circle
                                  cx={cx}
                                  cy={cy}
                                  r={R * 0.24}
                                  fill="#ffffff"
                                  opacity={0.92}
                              />

                                <text
                                    x={cx}
                                    y={cy - R * 0.03}
                                    textAnchor="middle"
                                    dominantBaseline="central"
                                    fill={diceNumber === 6 || diceNumber === 8 ? "red" : "black"}
                                    fontSize={R * 0.20}
                                    fontWeight="bold"
                                    style={{ pointerEvents: 'none', userSelect: 'none' }}
                                >
                                  {diceNumber}
                                </text>

                               {[...Array(dotCount)].map((_, i) => {
                                  const spacing = R * 0.035;
                                  const startX = cx - spacing * (dotCount - 1) / 2;

                                  return (
                                      <circle
                                          key={i}
                                          cx={startX + i * spacing}
                                          cy={cy + R * 0.11}
                                          r={R * 0.012}
                                          fill={diceNumber === 6 || diceNumber === 8 ? "red" : "black"}
                                          opacity={0.85}
                                          style={{ pointerEvents: 'none' }}
                                      />
                                  );
                                })}
                            </>
                            )
                        }

                        {hasRobber && (
                            <text
                                x={cx}
                                y={cy + R * 0.36}
                                textAnchor="middle"
                                dominantBaseline="central"
                                fill="black"
                                fontSize={R * 0.14}
                                fontWeight="bold"
                                style={{ pointerEvents: 'none', userSelect: 'none' }}
                            >
                              robber
                            </text>
                        )}

                        {canPlaceRobberHere && (
                            <g style={{ pointerEvents: 'none' }}>
                          <circle
                                  cx={cx}
                                  cy={cy}
                                  r={R * 0.30}
                                  fill="none"
                                  opacity={0.85}
                                  stroke="#1a3a5c"
                                  strokeWidth={Math.max(2, R * 0.035)}
                              >
                                <animate
                                    attributeName="r"
                                    values={`${R * 0.27};${R * 0.34};${R * 0.27}`}
                                    dur="1.1s"
                                    repeatCount="indefinite"
                                />
                                <animate
                                    attributeName="opacity"
                                    values="0.85;0.45;0.85"
                                    dur="1.1s"
                                    repeatCount="indefinite"
                                />
                              </circle>
                              <circle
                                  cx={cx}
                                  cy={cy}
                                  r={R * 0.38}
                                  fill="none"
                                  stroke="#ffffff"
                                  strokeWidth={Math.max(1, R * 0.018)}
                                  opacity={0.7}
                              />
                            </g>
                        )}

                      </g>
                  );
                })
            )}


            {PORT_CONFIGS.map((port, i) => {
              const [r1, c1] = port.v1;
              const [r2, c2] = port.v2;

              const x1 = getVertexPixelX(HEX_DX, VERTEX_ROW_COUNTS[r1], c1);
              const y1 = getVertexPixelY(R, HEX_DY, r1);
              const x2 = getVertexPixelX(HEX_DX, VERTEX_ROW_COUNTS[r2], c2);
              const y2 = getVertexPixelY(R, HEX_DY, r2);

              const shipX = x1 + port.shipDx * R;
              const shipY = y1 + port.shipDy * R;
              const shipSize = R * 0.75;

              const bridgeW = R * 0.24;
              const bridgeH = R * 0.4;
              const bx1 = x1 + port.bridgeDx1 * R;
              const by1 = y1 + port.bridgeDy1 * R;
              const bx2 = x2 + port.bridgeDx2 * R;
              const by2 = y2 + port.bridgeDy2 * R;

              const portType = vertexMatrix[r1][c1]?.port?.portType;
              const shipImg = portTypeToPortImage.get(portType);

              return (
                  <g key={`port-${i}`}>
                    <image
                        href={bridgeImg}
                        x={bx1}
                        y={by1}
                        width={bridgeW}
                        height={bridgeH}
                        transform={`rotate(${port.angle1}, ${bx1}, ${by1})`}
                        style={{ pointerEvents: 'none', userSelect: 'none' }}
                    />
                    <image
                        href={bridgeImg}
                        x={bx2}
                        y={by2}
                        width={bridgeW}
                        height={bridgeH}
                        transform={`rotate(${port.angle2}, ${bx2}, ${by2})`}
                        style={{ pointerEvents: 'none', userSelect: 'none' }}
                    />

                    <image
                        href={shipImg}
                        x={shipX}
                        y={shipY}
                        width={shipSize}
                        height={shipSize}
                        style={{ pointerEvents: 'none', userSelect: 'none' }}
                    />
                  </g>
              );
            })}

            {edgeMatrix.flatMap((edgeRow, row) =>
                edgeRow.map((edge, col) => {
                  const { mx, my } = getEdgePixelMidpoint(R, HEX_DX, HEX_DY, edgeRow.length, row, col);
                  const angle = getEdgeRenderAngle(row, col);
                  const halfLen = R * 0.38;
                  const halfThick = R * 0.05;

                  const isPendingEdge = pendingEdge?.row === row && pendingEdge?.col === col;
                  const road = edge.road;

                  const { dx, dy } = getPopupOffset(angle, R);
                  const popupx = mx + dx;
                  const popupy = my + dy;
                  const roadPriceKey = `road-${row}-${col}`;

                  if (road) {
                    const roadColor = colorStringToColorHex.get(road.owner.color)

                    return (
                        <rect
                            key={`edge-${row}-${col}`}
                            x={mx - halfLen}
                            y={my - halfThick}
                            width={halfLen * 2}
                            height={halfThick * 2}
                            rx={halfThick}
                            fill={roadColor}
                            stroke="#2b2a2d"
                            strokeWidth={Math.max(1, R * 0.020)}
                            transform={`rotate(${angle}, ${mx}, ${my})`}
                            style={{ pointerEvents: 'none' }}
                        />
                    );
                  }

                  return (
                    <g key={`edge-${row}-${col}`}>
                      {canUseBuildControls && (
                          <rect
                            x={mx - halfLen}
                            y={my - halfThick}
                            width={halfLen * 2}
                            height={halfThick * 2}
                            rx={halfThick}
                            fill="transparent"
                            stroke="white"
                            strokeWidth={Math.max(1, R * 0.025)}
                            transform={`rotate(${angle}, ${mx}, ${my})`}
                            style={{ cursor: 'pointer' }}
                            onPointerDown={stopBoardGesture}
                            onTouchStart={stopBoardGesture}
                            onClick={(e) => {
                              if (e.defaultPrevented) return;
                              e.stopPropagation();
                              setPendingEdge(isPendingEdge ? null : { row, col });
                              setPendingVertex(null);
                            }}
                          />
                      )}

                      {isPendingEdge && canUseBuildControls && (
                        <>
                          <g
                            style={{ cursor: 'pointer' }}
                            onPointerDown={stopBoardGesture}
                            onTouchStart={stopBoardGesture}
                            onMouseEnter={() => setHoveredPriceButton(roadPriceKey)}
                            onMouseLeave={() => setHoveredPriceButton(null)}
                            onClick={(e) => {
                              if (e.defaultPrevented) return;
                              e.stopPropagation();
                              requestBuildRoad(client, row, col);
                              setPendingEdge(null);
                            }}
                          >
                            <circle
                              cx={popupx}
                              cy={popupy}
                              r={R * 0.18}
                              fill="#2a5298"
                              stroke="white"
                              strokeWidth={Math.max(1, R * 0.02)}
                            />
                            <rect
                              x={popupx - R * 0.12}
                              y={popupy - R * 0.03}
                              width={R * 0.24}
                              height={R * 0.06}
                              rx={R * 0.04}
                              fill={colorStringToColorHex.get(myColor)}
                              stroke="#2b2a2d"
                              strokeWidth={Math.max(1, R * 0.015)}
                              style={{ pointerEvents: 'none' }}
                            />
                          </g>
                          {renderPricePopover(popupx, popupy - R * 0.42, ROAD_PRICE, roadPriceKey)}
                        </>
                      )}
                    </g>
                  );

                })
            )}

            {vertexMatrix.flatMap((vertexRow, row) =>
                vertexRow.map((vertex, col) => {
                  const cx = getVertexPixelX(HEX_DX, vertexRow.length, col);
                  const cy = getVertexPixelY(R, HEX_DY, row);

                  const isPending = pendingVertex?.row === row && pendingVertex?.col === col;
                  const house = vertex.house;
                  const housePriceKey = `house-${row}-${col}`;
                  const upgradePriceKey = `upgrade-${row}-${col}`;


                  if (house) {
                    const isSmall = house.houseType == 'SMALL';
                    const houseColor = house.owner.color;
                    let houseImage = null;
                    if (isSmall) {
                      houseImage = colorToSmallHouseImage.get(houseColor);
                    } else {
                      houseImage = colorToBigHouseImage.get(houseColor);
                    }
                    return (
                      <g key={`vertex-${row}-${col}`}>
                        <image
                          href={houseImage}
                          x={isSmall? cx - R * 0.24 : cx - R * 0.28}
                          y={isSmall? cy - R * 0.34: cy - R * 0.40}
                          width={isSmall? R * 0.52: R * 0.65}
                          height={isSmall? R * 0.52: R * 0.65}
                          style={{
                            pointerEvents: isSmall && canUseBuildControls ? 'auto' : 'none',
                            userSelect: 'none',
                            cursor: isSmall && canUseBuildControls ? 'pointer' : 'default'
                          }}
                          onPointerDown={isSmall && canUseBuildControls ? stopBoardGesture : undefined}
                          onTouchStart={isSmall && canUseBuildControls ? stopBoardGesture : undefined}
                          onClick={(e) => {
                            if (e.defaultPrevented) return;
                            if(!isSmall) return;
                            if(!canUseBuildControls) return;
                            e.stopPropagation();
                            setPendingVertex(isPending ? null : { row, col });
                            setPendingEdge(null);
                          }}
                        />
                        {isPending && isSmall && canUseBuildControls && (
                            <>
                              <g
                                  style={{ cursor: 'pointer' }}
                                  onPointerDown={stopBoardGesture}
                                  onTouchStart={stopBoardGesture}
                                  onMouseEnter={() => setHoveredPriceButton(upgradePriceKey)}
                                  onMouseLeave={() => setHoveredPriceButton(null)}
                                  onClick={(e) => {
                                    if (e.defaultPrevented) return;
                                    e.stopPropagation();
                                    requestUpgradeHouse(client, row, col);
                                    setPendingVertex(null);
                                  }}
                              >
                                <circle
                                    cx={cx}
                                    cy={cy - R * 0.32}
                                    r={R * 0.18}
                                    fill="#2a5298"
                                    stroke="white"
                                    strokeWidth={Math.max(1, R * 0.02)}
                                />
                                <image
                                    href={colorToBigHouseImage.get(myColor)}
                                    x={cx - R * 0.13}
                                    y={cy - R * 0.32 - R * 0.13}
                                    width={R * 0.26}
                                    height={R * 0.26}
                                    style={{ pointerEvents: 'none', userSelect: 'none' }}
                                />
                              </g>
                              {renderPricePopover(cx, cy - R * 0.74, UPGRADE_PRICE, upgradePriceKey)}
                            </>
                        )}

                      </g>
                    );
                  }

                  return (
                    <g key={`vertex-${row}-${col}`}>
                      {canUseBuildControls && (
                          <circle
                            cx={cx}
                            cy={cy}
                            r={R * 0.09}
                            fill="transparent"
                            stroke="white"
                            strokeWidth={Math.max(1, R * 0.025)}
                            style={{ cursor: 'pointer' }}
                            onPointerDown={stopBoardGesture}
                            onTouchStart={stopBoardGesture}
                            onClick={(e) => {
                              if (e.defaultPrevented) return;
                              e.stopPropagation();
                              setPendingVertex(isPending ? null : { row, col });
                              setPendingEdge(null);
                            }}
                          />
                      )}

                      {isPending && canUseBuildControls && (
                        <>
                          <g
                            style={{ cursor: 'pointer' }}
                            onPointerDown={stopBoardGesture}
                            onTouchStart={stopBoardGesture}
                            onMouseEnter={() => setHoveredPriceButton(housePriceKey)}
                            onMouseLeave={() => setHoveredPriceButton(null)}
                            onClick={(e) => {
                              if (e.defaultPrevented) return;
                              e.stopPropagation();
                              requestBuildHouse(client, row, col);
                              setPendingVertex(null);
                            }}
                          >
                            <circle
                              cx={cx}
                              cy={cy - R * 0.32}
                              r={R * 0.18}
                              fill="#2a5298"
                              stroke="white"
                              strokeWidth={Math.max(1, R * 0.02)}
                            />
                            <image
                              href={colorToSmallHouseImage.get(myColor)}
                              x={cx - R * 0.13}
                              y={cy - R * 0.32 - R * 0.13}
                              width={R * 0.26}
                              height={R * 0.26}
                              style={{ pointerEvents: 'none', userSelect: 'none' }}
                            />
                          </g>
                          {renderPricePopover(cx, cy - R * 0.74, HOUSE_PRICE, housePriceKey)}
                        </>
                      )}
                    </g>
                  );
                })
            )}

            {knightMoveRobberActive && hexMatrix.flatMap((hexRow, row) =>
                hexRow.map((hex, col) => {
                  if (hex.robber != null) {
                    return null;
                  }

                  const { cx, cy } = getHexPixelCenter(HEX_DX, HEX_DY, hexRow.length, row, col);
                  const hitAreaPoints = [
                    `${cx},${cy - HEX_H / 2}`,
                    `${cx + HEX_W / 2},${cy - HEX_H / 4}`,
                    `${cx + HEX_W / 2},${cy + HEX_H / 4}`,
                    `${cx},${cy + HEX_H / 2}`,
                    `${cx - HEX_W / 2},${cy + HEX_H / 4}`,
                    `${cx - HEX_W / 2},${cy - HEX_H / 4}`,
                  ].join(' ');

                  return (
                    <polygon
                      key={`robber-hit-${row}-${col}`}
                      points={hitAreaPoints}
                      fill="transparent"
                      style={{ cursor: 'pointer', pointerEvents: 'all' }}
                      onPointerDown={stopBoardGesture}
                      onTouchStart={stopBoardGesture}
                      onClick={(e) => {
                        if (e.defaultPrevented || !client) return;

                        e.stopPropagation();
                        const playerId = localStorage.getItem("playerId") ?? "";
                        const { turnId, turnPhase } = getTurnRequestMetadata();
                        if (!turnPhase) return;

                        client.publish({
                          destination: GAME_KNIGHT_MOVE_ROBBER,
                          body: JSON.stringify(new KnightMoveRobberRequest(playerId, turnId, turnPhase as TurnPhase, row, col)),
                        });
                        setKnightMoveRobberActive(false);
                      }}
                    />
                  );
                })
            )}

          </g>
    </svg>
  );

  return (
      <div ref={boardRef} className="board-panel">
        <div
          className="board-panzoom"
          onPointerDown={handlePanZoomPointerDown}
          onPointerMove={handlePanZoomPointerMove}
          onPointerUp={handlePanZoomPointerEnd}
          onPointerCancel={handlePanZoomPointerEnd}
        >
          <div
            className="board-panzoom__content"
            style={{
              transform: `translate(${mapValue.translation.x}px, ${mapValue.translation.y}px) scale(${mapValue.scale})`,
            }}
          >
            {boardSvg}
          </div>
        </div>

        <div className="board-map-controls">
          <button
            type="button"
            className="board-map-control-button"
            onClick={() => zoomBy(0.18)}
            disabled={mapValue.scale >= 2.7}
          >
            +
          </button>
          <button
            type="button"
            className="board-map-control-button"
            onClick={() => zoomBy(-0.18)}
            disabled={mapValue.scale <= 0.72}
          >
            -
          </button>
        </div>
      </div>
  );
}
