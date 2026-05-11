package com.catanteam.catan.model.game_models.TurnModels.TurnEvents;

import com.catanteam.catan.model.game_models.TurnModels.TurnEventType;
import lombok.Data;
import java.util.function.Consumer;


@Data
public abstract class TurnEvent<T> {
    protected TurnEventType type;
    // typed onStart that accepts a payload of type T
    protected Consumer<T> onStart;
    protected Consumer<T> onEnd;

    public TurnEvent(TurnEventType type, Consumer<T> onStart, Consumer<T> onEnd) {
        this.type = type;
        this.onStart = onStart;
        this.onEnd = onEnd;
    }

    public abstract void startEvent();

    public abstract void endEvent();

}