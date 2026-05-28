import type {TurnPhase} from "../../../GeneralTypes.ts";

export class KnightMoveRobberRequest {
  playerId: string;
  turnId: number;
  turnPhase: TurnPhase;
  row: number;
  col: number;

  constructor(playerId: string, turnId: number, turnPhase: TurnPhase, row: number, col: number) {
    this.playerId = playerId;
    this.turnId = turnId;
    this.turnPhase = turnPhase;
    this.row = row;
    this.col = col;
  }
}
