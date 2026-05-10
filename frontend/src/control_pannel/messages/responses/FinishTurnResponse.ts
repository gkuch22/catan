import { AbstractResponse } from "./abstract_response"

export class FinishTurnResponse extends AbstractResponse {
    nextPlayerId: string
    newVersion: number

    constructor(nextPlayerId: string, newVersion: number) {
        super();
        this.nextPlayerId = nextPlayerId
        this.newVersion = newVersion
    }
}