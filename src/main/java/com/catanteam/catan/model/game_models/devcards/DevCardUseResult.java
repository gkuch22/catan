package com.catanteam.catan.model.game_models.devcards;

public enum DevCardUseResult {
    OK,
    NOT_YOUR_TURN,
    TURN_ID_MISMATCH,
    PHASE_MISMATCH,
    CARD_NOT_OWNED,
    CARD_BOUGHT_THIS_TURN,
    CARD_ALREADY_USED_THIS_TURN,
    CARD_NOT_SUPPORTED
}
