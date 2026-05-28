import type {TurnPhase} from "../../../GeneralTypes.ts";

export class KnightTakeResourceRequest {
  playerId: string;
  turnId: number;
  turnPhase: TurnPhase;
  targetPlayerId: string;

  constructor(playerId: string, turnId: number, turnPhase: TurnPhase, targetPlayerId: string) {
    this.playerId = playerId;
    this.turnId = turnId;
    this.turnPhase = turnPhase;
    this.targetPlayerId = targetPlayerId;
  }
}
