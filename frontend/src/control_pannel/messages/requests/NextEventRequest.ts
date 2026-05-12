import { AbstractRequest } from "./AbstractRequests"

// like turnId this field enables user to specify which phase wants to forcefully end.
export const TurnPhase = {
    START_TIMER: "START_TIMER",
    DICE_ROLLED: "DICE_ROLLED",
    RESOURCES_DISTRIBUTED: "RESOURCES_DISTRIBUTED",
    PLAYER_ACTION: "PLAYER_ACTION",
    EMPTY_EVENT: "EMPTY_EVENT"
} as const

export type TurnPhase =
    (typeof TurnPhase)[keyof typeof TurnPhase]


export class NextEventRequest extends AbstractRequest {
    eventType: TurnPhase

    constructor(playerId: string, turnId: number, eventType: TurnPhase) {
        super(playerId, turnId);
        this.eventType = eventType;
    }
}