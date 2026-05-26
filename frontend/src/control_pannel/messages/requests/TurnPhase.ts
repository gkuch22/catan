
export const TurnPhase = {
    DICE_ACTION: "DICE_ACTION",
    PLAYER_ACTION: "PLAYER_ACTION",
    EMPTY_EVENT: "EMPTY_EVENT",
    ROAD_ACTION: "ROAD_ACTION",
    HOUSE_ACTION: "HOUSE_ACTION",
    MONOPOLY_ACTION: "MONOPOLY_ACTION",
} as const

export type TurnPhase =
    (typeof TurnPhase)[keyof typeof TurnPhase]
