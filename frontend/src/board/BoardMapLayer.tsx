import {memo} from 'react';
import type {RefObject} from 'react';
import type {Client} from '@stomp/stompjs';
import {
  diceNumberToDotCount,
  PORT_CONFIGS,
  portTypeToPortImage,
  resourceToImage,
  VERTEX_ROW_COUNTS,
} from './mappings.ts';
import {
  getHexPixelCenter,
  getVertexPixelX,
  getVertexPixelY,
} from './geometry.ts';
import type {Board as BoardData} from './types.ts';
import type {TurnPhase} from '../GeneralTypes.ts';
import robberImg from '../assets/robber.svg';
import bridgeImg from '../assets/port/bridge.png';
import {GAME_KNIGHT_MOVE_ROBBER} from '../control_pannel/GameConfig.ts';
import {KnightMoveRobberRequest} from '../dev-panel/messages/requests/KnightMoveRobberRequest.ts';
import {getTurnRequestMetadata} from '../turnSnapshot.ts';

interface BoardMapLayerProps {
  hexMatrix: BoardData['hexMatrix'];
  vertexMatrix: BoardData['vertexMatrix'];
  R: number;
  HEX_W: number;
  HEX_H: number;
  HEX_DX: number;
  HEX_DY: number;
  outlinePoints: string;
  knightMoveRobberActive: boolean;
  client: Client | null;
  waterOuterRef: RefObject<SVGPolygonElement | null>;
  waterInnerRef: RefObject<SVGPolygonElement | null>;
  islandRef: RefObject<SVGPolygonElement | null>;
  onMoveRobber: () => void;
}

function BoardMapLayer({
  hexMatrix,
  vertexMatrix,
  R,
  HEX_W,
  HEX_H,
  HEX_DX,
  HEX_DY,
  outlinePoints,
  knightMoveRobberActive,
  client,
  waterOuterRef,
  waterInnerRef,
  islandRef,
  onMoveRobber,
}: BoardMapLayerProps) {
  const publishMoveRobber = (row: number, col: number) => {
    if (!client) return;

    const playerId = localStorage.getItem('playerId') ?? '';
    const {turnId, turnPhase} = getTurnRequestMetadata();
    if (!turnPhase) return;

    client.publish({
      destination: GAME_KNIGHT_MOVE_ROBBER,
      body: JSON.stringify(new KnightMoveRobberRequest(playerId, turnId, turnPhase as TurnPhase, row, col)),
    });
    onMoveRobber();
  };

  return (
    <>
      <polygon
          ref={waterOuterRef}
          points={outlinePoints}
          fill="#346599"
          stroke="#346599"
          strokeWidth={R * 0.68}
          filter="url(#waves)"
      />
      <polygon
          ref={waterInnerRef}
          points={outlinePoints}
          fill="#a8d8ea"
          stroke="#a8d8ea"
          strokeWidth={R * 0.40}
          filter="url(#waves)"
      />
      <polygon
          ref={islandRef}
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
                      publishMoveRobber(row, col);
                    }}
                >
                  {canPlaceRobberHere && (
                      <polygon
                          points={hitAreaPoints}
                          fill="transparent"
                          onPointerDown={(ev) => ev.stopPropagation()}
                          onTouchStart={(ev) => ev.stopPropagation()}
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
                      <image
                          href={robberImg}
                          x={cx - R * 0.550}
                          y={cy - R * 0.32}
                          width={R * 0.55}
                          height={R * 0.74}
                          preserveAspectRatio="xMidYMid meet"
                          style={{ pointerEvents: 'none', userSelect: 'none' }}
                      />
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
    </>
  );
}

export default memo(BoardMapLayer);
