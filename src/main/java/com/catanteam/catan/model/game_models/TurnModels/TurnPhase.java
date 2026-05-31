package com.catanteam.catan.model.game_models.TurnModels;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum TurnPhase {
    EMPTY_EVENT,
    PLAYER_ACTION,
    DICE_ACTION,
    ROAD_ACTION,
    HOUSE_ACTION,
    MONOPOLY_ACTION,
    YEAR_OF_PLENTY_ACTION,
    DROP_CARDS_ACTION,
    KNIGHT_MOVE_ROBBER_ACTION,
    KNIGHT_TAKE_RESOURCE_ACTION;
}
