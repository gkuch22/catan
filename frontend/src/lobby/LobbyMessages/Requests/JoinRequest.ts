import { AbstractRequest } from './AbstractRequest.ts'

export class JoinRequest extends AbstractRequest {
    playerName: string
    playerId: string

    constructor(playerName: string, playerId: string) {
        super()
        this.playerName = playerName
        this.playerId = playerId
    }
}