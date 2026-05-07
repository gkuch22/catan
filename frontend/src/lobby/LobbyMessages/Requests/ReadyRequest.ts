import { AbstractRequest } from './AbstractRequest.ts'

export class ReadyRequest extends AbstractRequest {
    playerId: string

    constructor(playerId: string) {
        super()
        this.playerId = playerId
    }
}