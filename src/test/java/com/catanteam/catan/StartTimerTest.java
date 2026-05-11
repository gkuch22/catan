package com.catanteam.catan;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.LinkedBlockingQueue;

import com.catanteam.catan.model.game_models.TurnModels.TurnEventType;
import com.catanteam.catan.model.game_models.TurnModels.TurnEvents.StartTimer;
import com.catanteam.catan.model.game_models.GameContext;
import static org.mockito.Mockito.mock;

class StartTimerTest {
  @Test
  void test() throws InterruptedException {
    LinkedBlockingQueue<String> completionQueue = new LinkedBlockingQueue<>();
    GameContext ctx = new GameContext(null,
        mock(org.springframework.messaging.simp.SimpMessagingTemplate.class),
        completionQueue);

    StartTimer startTimer = new StartTimer(TurnEventType.START_TIMER,5000);
    startTimer.startEvent(ctx);

    // signalEventComplete() puts "DONE" into the queue — wait for it
    String signal = completionQueue.poll(6, TimeUnit.SECONDS);
    assertTrue("DONE".equals(signal), "Timer did not complete within expected time");
  }
}
