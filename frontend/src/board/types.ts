export type Resource = 'WOOD' | 'STONE' | 'WHEAT' | 'BRICK' | 'SHEEP' | 'DESERT';
export type Color = 'RED' | 'GREEN' | 'BLUE' | 'YELLOW';
export type HouseType = 'SMALL' | 'BIG';

export interface Vertex {
  row: number;
  col: number;
  house: House;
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
}

export interface House {
  row: number;
  col: number;
  color: Color;
  houseType: HouseType;
}

export interface Road {
  row: number;
  col: number;
  color: Color;
}

export interface Board {
  vertexMatrix: Vertex[][];
  edgeMatrix: Edge[][];
  hexMatrix: Hex[][];
}
