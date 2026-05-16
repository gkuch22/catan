
export const TurnPhase = {
    DICE_ACTION: "DICE_ACTION",
    PLAYER_ACTION: "PLAYER_ACTION",
    EMPTY_EVENT: "EMPTY_EVENT"
} as const

export type TurnPhase =
    (typeof TurnPhase)[keyof typeof TurnPhase]
