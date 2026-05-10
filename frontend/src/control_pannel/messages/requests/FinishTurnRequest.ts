import { AbstractRequest } from "./AbstractRequests"


export class FinishTurnRequest extends AbstractRequest {
    version: number

    constructor(playerId: string, version: number) {
        super(playerId);
        this.version = version;
    }
}