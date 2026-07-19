import {memo} from 'react';
import type {Client} from '@stomp/stompjs';
import {
  colorStringToColorHex,
  colorToBigHouseImage,
  colorToSmallHouseImage,
  resourceToResourceCardImage,
} from './mappings.ts';
import {
  getEdgePixelMidpoint,
  getEdgeRenderAngle,
  getPopupOffset,
  getVertexPixelX,
  getVertexPixelY,
} from './geometry.ts';
import {requestBuildHouse, requestBuildRoad, requestUpgradeHouse} from '../hooks.ts';
import type {Board as BoardData, Color, Resource} from './types.ts';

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

function stopBoardGesture(event: { stopPropagation: () => void }) {
  event.stopPropagation();
}

interface BoardInteractiveLayerProps {
  edgeMatrix: BoardData['edgeMatrix'];
  vertexMatrix: BoardData['vertexMatrix'];
  R: number;
  HEX_DX: number;
  HEX_DY: number;
  pendingEdge: { row: number; col: number } | null;
  pendingVertex: { row: number; col: number } | null;
  hoveredPriceButton: string | null;
  canUseBuildControls: boolean;
  myColor: Color;
  client: Client | null;
  setPendingEdge: (value: { row: number; col: number } | null) => void;
  setPendingVertex: (value: { row: number; col: number } | null) => void;
  setHoveredPriceButton: (value: string | null) => void;
}

function BoardInteractiveLayer({
  edgeMatrix,
  vertexMatrix,
  R,
  HEX_DX,
  HEX_DY,
  pendingEdge,
  pendingVertex,
  hoveredPriceButton,
  canUseBuildControls,
  myColor,
  client,
  setPendingEdge,
  setPendingVertex,
  setHoveredPriceButton,
}: BoardInteractiveLayerProps) {
  const renderPricePopover = (x: number, y: number, price: PriceItem[], key: string) => {
    if (hoveredPriceButton !== key) return null;

    const iconW = 22;
    const iconH = 29;
    const gap = 3;
    const pad = 5;
    const expandedPrice = price.flatMap((item) => Array.from({ length: item.count }, () => item.resource));
    const width = expandedPrice.length * iconW + Math.max(0, expandedPrice.length - 1) * gap + pad * 2;
    const height = iconH + pad * 2;
    const startX = x - width / 2 + pad;
    const startY = y - height / 2 + pad;

    return (
      <g style={{ pointerEvents: 'none' }} transform="translate(0, -5)">
        <rect
          x={x - width / 2}
          y={y - height / 2}
          width={width}
          height={height}
          rx={6}
          fill="#fffbf1"
          opacity={0.98}
          stroke="rgba(95, 50, 28, 0.24)"
          strokeWidth={1}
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

  return (
    <>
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
    </>
  );
}

export default memo(BoardInteractiveLayer);
