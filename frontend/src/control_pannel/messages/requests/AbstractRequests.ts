export class AbstractRequest {
    playerId: string
    version: number

    constructor(playerId: string,version:number) {
        this.playerId = playerId
        this.version = version
    }
}