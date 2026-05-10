import { AbstractResponse } from "./AbstractResponse.ts"

export class GameStartedResponse extends AbstractResponse {
    playerIds: string[]
    version: number;
    currentPlayerId: string;
}