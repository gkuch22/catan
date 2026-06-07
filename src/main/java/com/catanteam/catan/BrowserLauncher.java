package com.catanteam.catan;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.awt.*;

@Component
@Slf4j
public class BrowserLauncher {

  @EventListener(ApplicationReadyEvent.class)
  public void openBrowser() {
    try {
      Runtime.getRuntime().exec(new String[]{"cmd", "/c", "start", "http://localhost:8080"});
    } catch (Exception e) {
      log.warn("could not open browser automatically: {}", e.getMessage());
    }
  }

}
