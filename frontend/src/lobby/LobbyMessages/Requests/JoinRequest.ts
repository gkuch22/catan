import { AbstractRequest } from './AbstractRequest.ts'

export class JoinRequest extends AbstractRequest {
    playerName: string

    constructor(playerName: string) {
        super()
        this.playerName = playerName
    }
}