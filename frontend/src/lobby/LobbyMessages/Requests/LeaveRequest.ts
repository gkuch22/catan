import { AbstractRequest } from './AbstractRequest.ts'

export class LeaveRequest extends AbstractRequest {
    playerId: string

    constructor(playerId: string) {
        super()
        this.playerId = playerId
    }
}