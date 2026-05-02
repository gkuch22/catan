export type Resource = 'WOOD' | 'STONE' | 'WHEAT' | 'BRICK' | 'SHEEP' | 'DESERT';

export interface Vertex {
  row: number;
  col: number;
}

export interface Edge {
  row: number;
  col: number;
}

export interface Hex {
  row: number;
  col: number;
  resource: Resource;
  diceNumber: number;
}

export interface Board {
  vertexMatrix: Vertex[][];
  edgeMatrix: Edge[][];
  hexMatrix: Hex[][];
}
