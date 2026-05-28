import type {Resource} from "../../../board/types.ts";
import type {TurnPhase} from "../../../GeneralTypes.ts";

export class YearOfPlentyResourceRequest {
  playerId: string;
  turnId: number;
  turnPhase: TurnPhase;
  resources: Resource[];

  constructor(playerId: string, turnId: number, turnPhase: TurnPhase, resources: Resource[]) {
    this.playerId = playerId;
    this.turnId = turnId;
    this.turnPhase = turnPhase;
    this.resources = resources;
  }
}
