import { useEffect, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import type {Board, Resource} from './types/board';
import woodHex from './assets/tree-hex.png';
import stoneHex from './assets/stone-hex.png';
import brickHex from './assets/brick-hex.png';
import wheatHex from './assets/wheat-hex.png';
import sheepHex from './assets/sheep-hex.png';
import desertHex from './assets/desert-hex.png';

const PNG_ASPECT = 219 / 262;

const X_SPAN = 5 * Math.sqrt(3);
const Y_SPAN = 8;
const PAD_FACTOR = 3;

function computeR(viewportW: number, viewportH: number): number {
  const rFromWidth = viewportW / (X_SPAN + PAD_FACTOR);
  const rFromHeight = viewportH / (Y_SPAN + PAD_FACTOR);
  return Math.min(rFromWidth, rFromHeight);
}

function useViewportR(): number {
  const [r, setR] = useState(() => computeR(window.innerWidth, window.innerHeight));
  useEffect(() => {
    const onResize = () => setR(computeR(window.innerWidth, window.innerHeight));
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);
  return r;
}

function buildGeometry(R: number) {
  const HEX_H = 2 * R;
  const HEX_W = HEX_H * PNG_ASPECT;
  const HEX_DX = Math.sqrt(3) * R;
  const HEX_DY = 1.5 * R;

  const SVG_W = window.innerWidth;
  const SVG_H = window.innerHeight;
  const TX = SVG_W / 2;
  const TY = SVG_H / 2 - 3 * R;

  return { HEX_W, HEX_H, HEX_DX, HEX_DY, SVG_W, SVG_H, TX, TY };
}

function getVertexPixelX(HEX_DX: number, count: number, col: number): number {
  return -(count - 1) / 2 * HEX_DX + col * HEX_DX;
}

function getVertexPixelY(R: number, HEX_DY: number, row: number): number {
  const hexRow = Math.floor(row / 2);
  const frac = row % 2 === 0 ? -1 : -0.5;
  return hexRow * HEX_DY + frac * R;
}

function getEdgePixelMidpoint(R: number, HEX_DX: number, HEX_DY: number, count: number, row: number, col: number): { mx: number; my: number } {
  const spacing = row % 2 === 1 ? HEX_DX : HEX_DX / 2;
  return {
    mx: -(count - 1) / 2 * spacing + col * spacing,
    my: (getVertexPixelY(R, HEX_DY, row) + getVertexPixelY(R, HEX_DY, row + 1)) / 2,
  };
}

function getEdgeRenderAngle(row: number, col: number): number {
  if (row % 2 === 1) return 90;
  if (row < 6) return col % 2 === 0 ? -30 : 30;
  return col % 2 === 0 ? 30 : -30;
}

function getHexPixelCenter(HEX_DX: number, HEX_DY: number, count: number, row: number, col: number): { cx: number; cy: number } {
  return {
    cx: -(count - 1) / 2 * HEX_DX + col * HEX_DX,
    cy: row * HEX_DY,
  };
}

function useBoard(): Board | null {
  const [board, setBoard] = useState<Board | null>(null);
  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe('/topic/board', (msg) => {
          setBoard(JSON.parse(msg.body) as Board);
        });
        client.publish({ destination: '/app/init-board' });
      },
      onStompError: (frame) => console.error('STOMP error', frame),
    });
    client.activate();
    return () => { client.deactivate(); };
  }, []);
  return board;
}

const resourceToImage = new Map<Resource, string>([
    ["WOOD", woodHex],
    ["STONE", stoneHex],
    ["BRICK", brickHex],
    ["WHEAT", wheatHex],
    ["SHEEP", sheepHex],
    ["DESERT", desertHex]
]);


const diceNumberToDotCount = new Map<number, number>([
  [2, 1],
  [3, 2],
  [4, 3],
  [5, 4],
  [6, 5],
  [8, 5],
  [9, 4],
  [10, 3],
  [11, 2],
  [12, 1]
]);

export default function Game() {
  const board = useBoard();
  const R = useViewportR();

  if (!board) {
    return (
        <div style={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', background: '#1a3a5c' }}>
          <span style={{ color: 'white', fontFamily: 'sans-serif', fontSize: 20 }}>Connecting...</span>
        </div>
    );
  }

  const { HEX_W, HEX_H, HEX_DX, HEX_DY, SVG_W, SVG_H, TX, TY } = buildGeometry(R);
  const { vertexMatrix, edgeMatrix, hexMatrix } = board;

  return (
      <div style={{ width: '100vw', height: '100vh', background: '#1a3a5c', overflow: 'hidden' }}>
        <svg width={SVG_W} height={SVG_H}>
          <g transform={`translate(${TX}, ${TY})`}>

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
                edgeRow.map((_, col) => {
                  const { mx, my } = getEdgePixelMidpoint(R, HEX_DX, HEX_DY, edgeRow.length, row, col);
                  const angle = getEdgeRenderAngle(row, col);
                  const halfLen = R * 0.38;
                  const halfThick = R * 0.05;
                  return (
                      <rect
                          key={`edge-${row}-${col}`}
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
                          onClick={() => console.log(`road [${row}][${col}]`)}
                      />
                  );
                })
            )}

            {vertexMatrix.flatMap((vertexRow, row) =>
                vertexRow.map((_, col) => {
                  const cx = getVertexPixelX(HEX_DX, vertexRow.length, col);
                  const cy = getVertexPixelY(R, HEX_DY, row);
                  return (
                      <circle
                          key={`vertex-${row}-${col}`}
                          cx={cx}
                          cy={cy}
                          r={R * 0.09}
                          fill="transparent"
                          stroke="white"
                          strokeWidth={Math.max(1, R * 0.025)}
                          style={{ cursor: 'pointer' }}
                          onClick={() => console.log(`house [${row}][${col}]`)}
                      />
                  );
                })
            )}

          </g>
        </svg>
      </div>
  );
}
