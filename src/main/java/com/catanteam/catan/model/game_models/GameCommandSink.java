package com.catanteam.catan.model.game_models;

public interface GameCommandSink {
    void submitEventTimeout(int turnId, int eventIndex);

    void submitEventFinished(int turnId, int eventIndex);
}
