import { AbstractResponse } from "./AbstractResponse.ts"

export class GameStartedResponse extends AbstractResponse {
    playerIds!: string[]
    turnId!: number;
    currentPlayerId!: string;
}