import { AbstractResponse } from "./AbstractResponse.ts"

export class ReadyResponse extends AbstractResponse {
    playerId!: string
}