export const TurnPhase = {
    DICE_ACTION: "DICE_ACTION",
    PLAYER_ACTION: "PLAYER_ACTION",
    EMPTY_EVENT: "EMPTY_EVENT",
    ROAD_ACTION: "ROAD_ACTION",
    HOUSE_ACTION: "HOUSE_ACTION",
    MONOPOLY_ACTION: "MONOPOLY_ACTION",
    YEAR_OF_PLENTY_ACTION: "YEAR_OF_PLENTY_ACTION",
} as const

export type TurnPhase =
    (typeof TurnPhase)[keyof typeof TurnPhase]


export const DevCard = {
    KNIGHT: "KNIGHT",
    VICTORY_POINT: "VICTORY_POINT",
    ROAD_BUILDING: "ROAD_BUILDING",
    MONOPOLY: "MONOPOLY",
    YEAR_OF_PLENTY: "YEAR_OF_PLENTY",
} as const

export type DevCard =
    (typeof DevCard)[keyof typeof DevCard]
