import {useEffect, useMemo, useRef, useState} from 'react';
import type {MouseEvent, PointerEvent} from 'react';
import "./Board.css";
import {
  buildGeometry,
  getBoardOutlinePoints,
  computeR,
  useElementSize
} from "./geometry.ts";
import {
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
import BoardMapLayer from "./BoardMapLayer.tsx";
import BoardInteractiveLayer from "./BoardInteractiveLayer.tsx";
import type {TurnPhase} from "../GeneralTypes.ts";
import type {Color, Board as BoardData} from "./types.ts";
import {EventType} from "../control_pannel/messages/responses/EventType.ts";
import { applyTurnSnapshot, getTurnRequestMetadata } from "../turnSnapshot.ts";
import type { GameSyncResponse } from "../control_pannel/messages/responses/GameSyncResponse.ts";

const EMPTY_HEX_MATRIX: BoardData['hexMatrix'] = [];
const EMPTY_EDGE_MATRIX: BoardData['edgeMatrix'] = [];
const EMPTY_VERTEX_MATRIX: BoardData['vertexMatrix'] = [];

function stopBoardGesture(event: { stopPropagation: () => void }) {
  event.stopPropagation();
}

interface BoardProps {
  client: Client | null;
}

export default function Board({ client }: BoardProps) {
  const boardRef = useRef<HTMLDivElement | null>(null);
  const boardSize = useElementSize(boardRef);
  const board = useBoard(client);
  const R = computeR(boardSize.width, boardSize.height) * 0.92;
  const [pendingVertex, setPendingVertex] = useState<{ row: number; col: number } | null>(null);
  const [pendingEdge, setPendingEdge] = useState<{ row: number; col: number } | null>(null);
  const [knightMoveRobberActive, setKnightMoveRobberActive] = useState(false);
  const [hoveredPriceButton, setHoveredPriceButton] = useState<string | null>(null);
  const [zoom, setZoom] = useState(1);
  const [pan, setPan] = useState({ x: 0, y: 0 });
  const pointersRef = useRef<Map<number, { x: number; y: number }>>(new Map());
  const panGestureRef = useRef<{ startX: number; startY: number; panX: number; panY: number; curX: number; curY: number; moved: boolean } | null>(null);
  const pinchGestureRef = useRef<{ startDist: number; startZoom: number; curZoom: number } | null>(null);
  const gestureListenersActiveRef = useRef(false);
  const suppressClickRef = useRef(false);
  const zoomGroupRef = useRef<SVGGElement>(null);
  const waterOuterRef = useRef<SVGPolygonElement>(null);
  const waterInnerRef = useRef<SVGPolygonElement>(null);
  const islandRef = useRef<SVGPolygonElement>(null);
  const isGesturingRef = useRef(false);
  const rafRef = useRef<number | null>(null);
  const pendingTransformRef = useRef<{ x: number; y: number; z: number } | null>(null);

  const players = useScoreboard(client);
  const localPlayerId = localStorage.getItem("playerId") ?? "";
  const isMyTurn = players.some(p => p.id === localPlayerId && p.currentTurn);
  const canUseBuildControls = isMyTurn && !knightMoveRobberActive;
  const myColor = players.find(p => p.id === localPlayerId)?.color as Color;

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

  useEffect(() => {
    const el = boardRef.current;
    if (!el) return;

    const onWheel = (e: WheelEvent) => {
      e.preventDefault();
      setZoom((z) => {
        const factor = e.deltaY < 0 ? 1.12 : 1 / 1.12;
        return Math.min(2.6, Math.max(1, z * factor));
      });
    };

    el.addEventListener('wheel', onWheel, { passive: false });
    return () => el.removeEventListener('wheel', onWheel);
  }, []);

  useEffect(() => {
    if (zoom === 1) {
      setPan((p) => (p.x === 0 && p.y === 0 ? p : { x: 0, y: 0 }));
    }
  }, [zoom]);

  const { HEX_W, HEX_H, HEX_DX, HEX_DY, SVG_W, SVG_H, TX, TY } = buildGeometry(R, boardSize.width, boardSize.height);
  const hexMatrix = board?.hexMatrix ?? EMPTY_HEX_MATRIX;
  const edgeMatrix = board?.edgeMatrix ?? EMPTY_EDGE_MATRIX;
  const vertexMatrix = board?.vertexMatrix ?? EMPTY_VERTEX_MATRIX;

  const outlinePoints = getBoardOutlinePoints(HEX_DX, HEX_DY, R);

  const handleMoveRobberDone = () => setKnightMoveRobberActive(false);

  const mapLayer = useMemo(() => (
    <BoardMapLayer
      hexMatrix={hexMatrix}
      vertexMatrix={vertexMatrix}
      R={R}
      HEX_W={HEX_W}
      HEX_H={HEX_H}
      HEX_DX={HEX_DX}
      HEX_DY={HEX_DY}
      outlinePoints={outlinePoints}
      knightMoveRobberActive={knightMoveRobberActive}
      client={client}
      waterOuterRef={waterOuterRef}
      waterInnerRef={waterInnerRef}
      islandRef={islandRef}
      onMoveRobber={handleMoveRobberDone}
    />
  ), [hexMatrix, vertexMatrix, R, HEX_W, HEX_H, HEX_DX, HEX_DY, outlinePoints, knightMoveRobberActive, client]);

  const interactiveLayer = useMemo(() => (
    <BoardInteractiveLayer
      edgeMatrix={edgeMatrix}
      vertexMatrix={vertexMatrix}
      R={R}
      HEX_DX={HEX_DX}
      HEX_DY={HEX_DY}
      pendingEdge={pendingEdge}
      pendingVertex={pendingVertex}
      hoveredPriceButton={hoveredPriceButton}
      canUseBuildControls={canUseBuildControls}
      myColor={myColor}
      client={client}
      setPendingEdge={setPendingEdge}
      setPendingVertex={setPendingVertex}
      setHoveredPriceButton={setHoveredPriceButton}
    />
  ), [edgeMatrix, vertexMatrix, R, HEX_DX, HEX_DY, pendingEdge, pendingVertex, hoveredPriceButton, canUseBuildControls, myColor, client]);

  const distanceBetween = (a: { x: number; y: number }, b: { x: number; y: number }) =>
    Math.hypot(a.x - b.x, a.y - b.y);

  const setGesturingVisuals = (active: boolean) => {
    if (isGesturingRef.current === active) return;
    isGesturingRef.current = active;

    waterOuterRef.current?.setAttribute('filter', active ? 'none' : 'url(#waves)');
    waterInnerRef.current?.setAttribute('filter', active ? 'none' : 'url(#waves)');
    islandRef.current?.setAttribute('filter', active ? 'none' : 'url(#island)');

    if (!active && rafRef.current != null) {
      cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
      pendingTransformRef.current = null;
    }
  };

  const applyLiveTransform = (px: number, py: number, z: number) => {
    const g = zoomGroupRef.current;
    if (g) {
      g.setAttribute(
        'transform',
        `translate(${px} ${py}) translate(${SVG_W / 2} ${SVG_H / 2}) scale(${z}) translate(${-SVG_W / 2} ${-SVG_H / 2})`,
      );
    }
  };

  const scheduleLiveTransform = (px: number, py: number, z: number) => {
    pendingTransformRef.current = { x: px, y: py, z };
    if (rafRef.current != null) return;
    rafRef.current = requestAnimationFrame(() => {
      rafRef.current = null;
      const t = pendingTransformRef.current;
      if (t) applyLiveTransform(t.x, t.y, t.z);
    });
  };

  const MOVE_THRESHOLD = 10;

  const handlePointerMove = (ev: globalThis.PointerEvent) => {
    if (!pointersRef.current.has(ev.pointerId)) return;
    pointersRef.current.set(ev.pointerId, { x: ev.clientX, y: ev.clientY });

    if (pinchGestureRef.current && pointersRef.current.size === 2) {
      const [p1, p2] = Array.from(pointersRef.current.values());
      const dist = distanceBetween(p1, p2);
      const ratio = dist / pinchGestureRef.current.startDist;
      pinchGestureRef.current.curZoom = Math.min(2.6, Math.max(1, pinchGestureRef.current.startZoom * ratio));
      suppressClickRef.current = true;
      const p = panGestureRef.current;
      scheduleLiveTransform(p ? p.curX : pan.x, p ? p.curY : pan.y, pinchGestureRef.current.curZoom);
      return;
    }

    const d = panGestureRef.current;
    if (!d) return;
    const dx = ev.clientX - d.startX;
    const dy = ev.clientY - d.startY;
    if (!d.moved && (Math.abs(dx) > MOVE_THRESHOLD || Math.abs(dy) > MOVE_THRESHOLD)) {
      d.moved = true;
      suppressClickRef.current = true;
      setGesturingVisuals(true);
    }
    d.curX = d.panX + dx;
    d.curY = d.panY + dy;
    scheduleLiveTransform(d.curX, d.curY, zoom);
  };

  const detachGestureListeners = () => {
    window.removeEventListener('pointermove', handlePointerMove);
    window.removeEventListener('pointerup', handlePointerEnd);
    window.removeEventListener('pointercancel', handlePointerEnd);
    gestureListenersActiveRef.current = false;
  };

  function handlePointerEnd(ev: globalThis.PointerEvent) {
    pointersRef.current.delete(ev.pointerId);

    if (pinchGestureRef.current && pointersRef.current.size < 2) {
      setZoom(pinchGestureRef.current.curZoom);
      pinchGestureRef.current = null;
    }

    if (pointersRef.current.size === 0) {
      const d = panGestureRef.current;
      panGestureRef.current = null;
      if (d) setPan({ x: d.curX, y: d.curY });
      setGesturingVisuals(false);
      detachGestureListeners();
    } else if (pointersRef.current.size === 1 && zoom > 1) {
      const [remaining] = Array.from(pointersRef.current.values());
      panGestureRef.current = {
        startX: remaining.x,
        startY: remaining.y,
        panX: pan.x,
        panY: pan.y,
        curX: pan.x,
        curY: pan.y,
        moved: false,
      };
    }
  }

  const handleBoardPointerDown = (e: PointerEvent<SVGSVGElement>) => {
    if (pointersRef.current.size >= 2 && !pinchGestureRef.current) {
      pointersRef.current.clear();
    }

    pointersRef.current.set(e.pointerId, { x: e.clientX, y: e.clientY });

    if (pointersRef.current.size === 2) {
      panGestureRef.current = null;
      const [p1, p2] = Array.from(pointersRef.current.values());
      pinchGestureRef.current = { startDist: distanceBetween(p1, p2), startZoom: zoom, curZoom: zoom };
      suppressClickRef.current = true;
      setGesturingVisuals(true);
    } else if (pointersRef.current.size === 1 && zoom > 1) {
      pinchGestureRef.current = null;
      panGestureRef.current = {
        startX: e.clientX,
        startY: e.clientY,
        panX: pan.x,
        panY: pan.y,
        curX: pan.x,
        curY: pan.y,
        moved: false,
      };
    }

    if (!gestureListenersActiveRef.current) {
      gestureListenersActiveRef.current = true;
      window.addEventListener('pointermove', handlePointerMove);
      window.addEventListener('pointerup', handlePointerEnd);
      window.addEventListener('pointercancel', handlePointerEnd);
    }
  };

  const handleBoardClickCapture = (e: MouseEvent<SVGSVGElement>) => {
    if (suppressClickRef.current) {
      suppressClickRef.current = false;
      e.stopPropagation();
    }
  };

  useEffect(() => {
    return () => {
      if (gestureListenersActiveRef.current) {
        detachGestureListeners();
      }
      if (rafRef.current != null) {
        cancelAnimationFrame(rafRef.current);
      }
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  if (!board) {
    return (
        <div ref={boardRef} style={{ minHeight: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center', background: '#1a3a5c' }}>
          <span style={{ color: 'white', fontFamily: 'sans-serif', fontSize: 20 }}>Connecting...</span>
        </div>
    );
  }

  const livePanX = panGestureRef.current ? panGestureRef.current.curX : pan.x;
  const livePanY = panGestureRef.current ? panGestureRef.current.curY : pan.y;
  const liveZoom = pinchGestureRef.current ? pinchGestureRef.current.curZoom : zoom;

  const boardSvg = (
    <svg
              width={SVG_W}
              height={SVG_H}
              style={{ overflow: 'visible', cursor: zoom > 1 ? 'grab' : undefined }}
              onPointerDownCapture={handleBoardPointerDown}
              onClickCapture={handleBoardClickCapture}
              onClick={(e) => {
                if (e.defaultPrevented) return;
                setPendingVertex(null);
                setPendingEdge(null);
              }}>
            <BoardDefs R={R} />

          <g ref={zoomGroupRef} style={{ willChange: 'transform' }} transform={`translate(${livePanX} ${livePanY}) translate(${SVG_W / 2} ${SVG_H / 2}) scale(${liveZoom}) translate(${-SVG_W / 2} ${-SVG_H / 2})`}>
          <g transform={`translate(${TX}, ${TY})`}>
            {mapLayer}
            {interactiveLayer}

            {knightMoveRobberActive && hexMatrix.flatMap((hexRow, row) =>
                hexRow.map((hex, col) => {
                  if (hex.robber != null) {
                    return null;
                  }

                  const cx = -(hexRow.length - 1) / 2 * HEX_DX + col * HEX_DX;
                  const cy = row * HEX_DY;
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
          </g>
    </svg>
  );

  return (
      <div ref={boardRef} className="board-panel">
        {boardSvg}
      </div>
  );
}
