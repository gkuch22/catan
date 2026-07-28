package com.catanteam.catan;

import com.catanteam.catan.service.NetworkInfoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;


@Component
@Slf4j
public class BrowserLauncher {

  private final NetworkInfoService networkInfoService;

  public BrowserLauncher(NetworkInfoService networkInfoService) {
    this.networkInfoService = networkInfoService;
  }

  @EventListener(ApplicationReadyEvent.class)
  public void openBrowser() {
    try {
      String url = networkInfoService.getLobbyShareInfo().getUrl();
      String os = System.getProperty("os.name").toLowerCase();

      if (os.contains("win")) {
        Runtime.getRuntime().exec(new String[]{"cmd", "/c", "start", url});
      } else if (os.contains("mac")) {
        Runtime.getRuntime().exec(new String[]{"open", url});
      } else {
        Runtime.getRuntime().exec(new String[]{"xdg-open", url});
      }
    } catch (Exception e) {
      log.warn("could not open browser automatically: {}", e.getMessage());
    }
  }

}
