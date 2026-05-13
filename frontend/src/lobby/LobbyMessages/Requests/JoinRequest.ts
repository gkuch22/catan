import { AbstractRequest } from "./AbstractRequest"

export class JoinRequest extends AbstractRequest{
    playerName: string

    constructor(playerName: string,playerId:string='') {
        super(playerId)
        this.playerName = playerName
    }
}