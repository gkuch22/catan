import { AbstractRequest } from "./AbstractRequests"


export class NextEventRequest extends AbstractRequest {
    version: number

    constructor(playerId: string, version: number) {
        super(playerId);
        this.version = version;
    }
}