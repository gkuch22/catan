import { AbstractResponse } from "./AbstractResponse"

export class JoinResponse extends AbstractResponse {
    playerId!: string
    playerName!: string
    itsYou!: boolean
}