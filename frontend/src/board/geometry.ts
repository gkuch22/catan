import {useEffect, useState} from "react";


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

export function buildGeometry(R: number) {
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

