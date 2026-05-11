import { AbstractRequest } from "./AbstractRequests"

// like version this field enables user to specify which type of event wants to forcefully end.
export const TurnEventType = {
    START_TIMER: "START_TIMER",
    DICE_ROLLED: "DICE_ROLLED",
    RESOURCES_DISTRIBUTED: "RESOURCES_DISTRIBUTED",
    PLAYER_ACTION: "PLAYER_ACTION",
    EMPTY_EVENT: "EMPTY_EVENT"
} as const

export type TurnEventType =
  (typeof TurnEventType)[keyof typeof TurnEventType]


export class NextEventRequest extends AbstractRequest {
    eventType: TurnEventType

    constructor(playerId: string, version: number, eventType: TurnEventType) {
        super(playerId,version);
        this.eventType = eventType;
    }
}