export type Resource = 'WOOD' | 'STONE' | 'WHEAT' | 'BRICK' | 'SHEEP' | 'DESERT';
export type Color = 'RED' | 'GREEN' | 'BLUE' | 'YELLOW';
export type HouseType = 'SMALL' | 'BIG';
export type PortType = 'WOOD' | 'STONE' | 'WHEAT' | 'BRICK' | 'SHEEP' | 'THREE';

export const EXCHANGE_RESOURCES = ['WOOD', 'STONE', 'WHEAT', 'BRICK', 'SHEEP'] as const;
export type ExchangeResource = typeof EXCHANGE_RESOURCES[number];

export interface Vertex {
  row: number;
  col: number;
  house: House;
  port: Port;
}

export interface Edge {
  row: number;
  col: number;
  road: Road;
}

export interface Hex {
  row: number;
  col: number;
  resource: Resource;
  diceNumber: number;
  robber: Robber | null;
}

export interface House {
  row: number;
  col: number;
  owner: Player;
  houseType: HouseType;
}

export interface Port {
  portType: PortType;
}

export interface Road {
  row: number;
  col: number;
  owner: Player;
}

export interface Player {
  name: String;
  id: String;
  color: Color;
}

export interface Robber{
  row: number
  col: number
}

export interface Board {
  vertexMatrix: Vertex[][];
  edgeMatrix: Edge[][];
  hexMatrix: Hex[][];
}

export type PortConfig = {
  v1: [number, number];
  v2: [number, number];
  shipDx: number;
  shipDy: number;
  bridgeDx1: number;
  bridgeDy1: number;
  angle1: number;
  bridgeDx2: number;
  bridgeDy2: number;
  angle2: number;
};

export type PlayerExchangeOffer = {
  offerId: string;
  fromPlayerId: string;
  offering: Record<string, number>;
  requesting: Record<string, number>;
}

export type ExchangeAccepted = {
  offerId: string;
  fromPlayerId: string;
}
