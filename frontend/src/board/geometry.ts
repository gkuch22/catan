import {useEffect, useState} from "react";
import type {RefObject} from "react";

import {VERTEX_ROW_COUNTS} from "./mappings.ts";


export const PNG_ASPECT = 219 / 262;
export const X_SPAN = 5 * Math.sqrt(3);
export const Y_SPAN = 8;
export const PAD_FACTOR = 1;

export function computeR(viewportW: number, viewportH: number): number {
  const rFromWidth = viewportW / (X_SPAN + PAD_FACTOR);
  const rFromHeight = viewportH / (Y_SPAN + PAD_FACTOR);
  return Math.min(rFromWidth, rFromHeight);
}

export function useViewportR(): number {
  const [r, setR] = useState(() => computeR(window.innerWidth, window.innerHeight));
  useEffect(() => {
    const onResize = () => setR(computeR(window.innerWidth, window.innerHeight));
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);
  return r;
}

export function useElementSize<T extends HTMLElement>(ref: RefObject<T | null>): { width: number; height: number } {
  const [size, setSize] = useState({ width: window.innerWidth, height: window.innerHeight });

  useEffect(() => {
    const element = ref.current;
    if (!element) return;

    const updateSize = () => {
      const { width, height } = element.getBoundingClientRect();
      setSize((previousSize) => {
        if (previousSize.width === width && previousSize.height === height) {
          return previousSize;
        }

        return { width, height };
      });
    };

    updateSize();
    const resizeObserver = new ResizeObserver(updateSize);
    resizeObserver.observe(element);

    return () => {
      resizeObserver.disconnect();
    };
  }, [ref]);

  return size;
}

export function buildGeometry(R: number, viewportW: number = window.innerWidth, viewportH: number = window.innerHeight) {
  const HEX_H = 2 * R;
  const HEX_W = HEX_H * PNG_ASPECT;
  const HEX_DX = Math.sqrt(3) * R;
  const HEX_DY = 1.5 * R;

  const SVG_W = viewportW;
  const SVG_H = viewportH;
  const TX = SVG_W / 2;
  const TY = SVG_H / 2 - 3 * R;

  return { HEX_W, HEX_H, HEX_DX, HEX_DY, SVG_W, SVG_H, TX, TY };
}

export function getBoardOutlinePoints(HEX_DX: number, HEX_DY: number, R: number): string {
  const vx = (row: number, col: number) => getVertexPixelX(HEX_DX, VERTEX_ROW_COUNTS[row], col);
  const vy = (row: number) => getVertexPixelY(R, HEX_DY, row);
  const pt = (row: number, col: number) => ({ x: vx(row, col), y: vy(row) });

  const points: { x: number; y: number }[] = [];

  for (let i = 0; i < VERTEX_ROW_COUNTS[0]; i++) {
    points.push(pt(0, i));
    points.push(pt(1, i + 1));
  }

  for (let row = 2; row <= 10; row += 2) {
    points.push(pt(row, VERTEX_ROW_COUNTS[row] - 1));
    points.push(pt(row + 1, VERTEX_ROW_COUNTS[row + 1] - 1));
  }

  for (let i = VERTEX_ROW_COUNTS[11] - 1; i >= 0; i--) {
    points.push(pt(11, i));
    points.push(pt(10, i));
  }

  for (let row = 9; row >= 1; row -= 2) {
    points.push(pt(row, 0));
    points.push(pt(row - 1, 0));
  }

  return points.map(p => `${p.x},${p.y}`).join(' ');
}

export function getVertexPixelX(HEX_DX: number, count: number, col: number): number {
  return -(count - 1) / 2 * HEX_DX + col * HEX_DX;
}

export function getVertexPixelY(R: number, HEX_DY: number, row: number): number {
  const hexRow = Math.floor(row / 2);
  const frac = row % 2 === 0 ? -1 : -0.5;
  return hexRow * HEX_DY + frac * R;
}

export function getEdgePixelMidpoint(R: number, HEX_DX: number, HEX_DY: number, count: number, row: number, col: number): { mx: number; my: number } {
  const spacing = row % 2 === 1 ? HEX_DX : HEX_DX / 2;
  return {
    mx: -(count - 1) / 2 * spacing + col * spacing,
    my: (getVertexPixelY(R, HEX_DY, row) + getVertexPixelY(R, HEX_DY, row + 1)) / 2,
  };
}

export function getEdgeRenderAngle(row: number, col: number): number {
  if (row % 2 === 1) return 90;
  if (row < 6) return col % 2 === 0 ? -30 : 30;
  return col % 2 === 0 ? 30 : -30;
}

export function getHexPixelCenter(HEX_DX: number, HEX_DY: number, count: number, row: number, col: number): { cx: number; cy: number } {
  return {
    cx: -(count - 1) / 2 * HEX_DX + col * HEX_DX,
    cy: row * HEX_DY,
  };
}

export function getPopupOffset(angle: number, R: number): { dx: number; dy: number } {
  if (angle === 90) {
    return {dx: -R * 0.32, dy: 0};
  }
  if (angle === -30) {
    return {dx: -R * 0.12, dy: -R * 0.28};
  }
  return {dx: R * 0.12, dy: -R * 0.28};
}
