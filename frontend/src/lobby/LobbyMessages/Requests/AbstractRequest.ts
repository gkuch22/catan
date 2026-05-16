export class AbstractRequest {
    playerId: string

    constructor(playerId: string='') {
        this.playerId = playerId
    }
}