import { AbstractRequest } from './AbstractRequest.ts'

export class OpenPageRequest extends AbstractRequest {
    playerId: string

    constructor(playerId: string) {
        super()
        this.playerId = playerId
    }
}