import {useState} from 'react';
import {colorToBigHouseImage, colorToSmallHouseImage, diceNumberToDotCount, resourceToImage} from "./mappings.ts";
import {
  buildGeometry, getBoardOutlinePoints,
  getEdgePixelMidpoint,
  getEdgeRenderAngle,
  getHexPixelCenter, getVertexPixelX, getVertexPixelY, useViewportR
} from "./geometry.ts";
import {requestBuildHouse, requestBuildRoad, requestUpgradeHouse, useBoard} from "../hooks.ts";

import houseSmallRed from "../assets/house/small/house-small-red.png";
import type {Client} from "@stomp/stompjs";
import BoardDefs from "./BoardDefs.tsx";

function getPopupOffset(angle: number, R: number): { dx: number; dy: number } {
  if (angle === 90) {
    return { dx: -R * 0.32, dy: 0 };
  }
  if (angle === -30) {
    return { dx: -R * 0.12, dy: -R * 0.28 };
  }
  return { dx: R * 0.12, dy: -R * 0.28 };
}


interface BoardProps {
  client: Client | null;
}

export default function Board({ client }: BoardProps) {
  const board = useBoard(client);
  const R = useViewportR();
  const [pendingVertex, setPendingVertex] = useState<{ row: number; col: number } | null>(null);
  const [pendingEdge, setPendingEdge] = useState<{ row: number; col: number } | null>(null);


  if (!board) {
    return (
        <div style={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', background: '#1a3a5c' }}>
          <span style={{ color: 'white', fontFamily: 'sans-serif', fontSize: 20 }}>Connecting...</span>
        </div>
    );
  }

  const { HEX_W, HEX_H, HEX_DX, HEX_DY, SVG_W, SVG_H, TX, TY } = buildGeometry(R);
  const { vertexMatrix, edgeMatrix, hexMatrix } = board;

  const outlinePoints = getBoardOutlinePoints(HEX_DX, HEX_DY, R);

  return (
      <div style={{ width: '100vw', height: '100vh', background: '#1a3a5c', overflow: 'hidden' }}>
        <svg
            width={SVG_W}
            height={SVG_H}
            onClick={() => {
              setPendingVertex(null);
              setPendingEdge(null);
            }}>
          <BoardDefs R={R} />

          <g transform={`translate(${TX}, ${TY})`}>
            <polygon
                points={outlinePoints}
                fill="#346599"
                stroke="#346599"
                strokeWidth={R * 0.54}
                filter="url(#waves)"
            />
            <polygon
                points={outlinePoints}
                fill="#a8d8ea"
                stroke="#a8d8ea"
                strokeWidth={R * 0.30}
                filter="url(#waves)"
            />
            <polygon
                points={outlinePoints}
                fill="#f5d793"
                stroke="#f5d793"
                strokeWidth={R * 0.08}
                filter="url(#island)"
            />

            {hexMatrix.flatMap((hexRow, row) =>
                hexRow.map((hex, col) => {
                  const { cx, cy } = getHexPixelCenter(HEX_DX, HEX_DY, hexRow.length, row, col);
                  const image = resourceToImage.get(hex.resource);
                  const diceNumber = hex.diceNumber;
                  const dotCount = diceNumberToDotCount.get(diceNumber) ?? 0;

                  return (
                      <g key={`hex-${row}-${col}`}>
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


                      </g>
                  );
                })
            )}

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

                  if (road) {
                    return (
                        <rect
                            key={`edge-${row}-${col}`}
                            x={mx - halfLen}
                            y={my - halfThick}
                            width={halfLen * 2}
                            height={halfThick * 2}
                            rx={halfThick}
                            fill="#fd6758"
                            stroke="#2b2a2d"
                            strokeWidth={Math.max(1, R * 0.025)}
                            transform={`rotate(${angle}, ${mx}, ${my})`}
                            style={{ pointerEvents: 'none' }}
                        />
                    );
                  }

                  return (
                    <g key={`edge-${row}-${col}`}>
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
                        onClick={(e) => {
                          e.stopPropagation();
                          setPendingEdge(isPendingEdge ? null : { row, col });
                          setPendingVertex(null);
                        }}
                      />

                      {isPendingEdge && (
                        <g
                          style={{ cursor: 'pointer' }}
                          onClick={(e) => {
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
                            fill="#fd6758"
                            stroke="#2b2a2d"
                            strokeWidth={Math.max(1, R * 0.015)}
                            style={{ pointerEvents: 'none' }}
                          />
                        </g>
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


                  if (house) {
                    const isSmall = house.houseType == 'SMALL';
                    let houseImage = null;
                    if (isSmall) {
                      houseImage = colorToSmallHouseImage.get('RED');
                    } else {
                      houseImage = colorToBigHouseImage.get('RED');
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
                            pointerEvents: !isSmall ? 'none' : 'auto',
                            userSelect: 'none',
                            cursor: !isSmall ? 'default' : 'pointer'
                          }}
                          onClick={(e) => {
                            if(!isSmall) return;
                            e.stopPropagation();
                            setPendingVertex(isPending ? null : { row, col });
                            setPendingEdge(null);
                          }}
                        />
                        {isPending && isSmall && (
                            <g
                                style={{ cursor: 'pointer' }}
                                onClick={(e) => {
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
                                  href={colorToBigHouseImage.get('RED')}
                                  x={cx - R * 0.13}
                                  y={cy - R * 0.32 - R * 0.13}
                                  width={R * 0.26}
                                  height={R * 0.26}
                                  style={{ pointerEvents: 'none', userSelect: 'none' }}
                              />
                            </g>
                        )}

                      </g>
                    );
                  }

                  return (
                    <g key={`vertex-${row}-${col}`}>
                      <circle
                        cx={cx}
                        cy={cy}
                        r={R * 0.09}
                        fill="transparent"
                        stroke="white"
                        strokeWidth={Math.max(1, R * 0.025)}
                        style={{ cursor: 'pointer' }}
                        onClick={(e) => {
                          e.stopPropagation();
                          setPendingVertex(isPending ? null : { row, col });
                          setPendingEdge(null);
                        }}
                      />

                      {isPending && (
                        <g
                          style={{ cursor: 'pointer' }}
                          onClick={(e) => {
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
                            href={houseSmallRed}
                            x={cx - R * 0.13}
                            y={cy - R * 0.32 - R * 0.13}
                            width={R * 0.26}
                            height={R * 0.26}
                            style={{ pointerEvents: 'none', userSelect: 'none' }}
                          />
                        </g>
                      )}
                    </g>
                  );
                })
            )}

          </g>
        </svg>
      </div>
  );
}
