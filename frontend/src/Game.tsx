import {useEffect, useRef, useState} from "react";
import { QRCodeSVG } from "qrcode.react";
import Board from "./board/Board.tsx";
import ControlPanel from "./control_pannel/controll_panel.tsx";
import {useStompClient} from "./hooks.ts";
import ResourcePanel from "./resource-panel/ResourcePanel.tsx";
import DevPanel from "./dev-panel/DevPanel.tsx";
import ScoreboardPanel from "./scoreboard-panel/ScoreboardPanel.tsx";
import LoggerPanel from "./logger-panel/LoggerPanel.tsx";
import BankPanel from "./bank-panel/BankPanel.tsx";
import BuildingBankPanel from "./building_bank_panel/buildingbank.tsx";
import {BankIcon, LogsIcon, ScoreboardIcon} from "./mobile-panel-icons.tsx";
import * as GameConfig from "./control_pannel/GameConfig.ts";
import { copyTextToClipboard } from "./clipboard.ts";
import "./Game.css";

type MobilePanel = "bank" | "scoreboard" | "logs" | null;

export default function Game() {
  const client = useStompClient();
  const [mobilePanel, setMobilePanel] = useState<MobilePanel>(null);
  const [shareUrl, setShareUrl] = useState("");
  const [shareHost, setShareHost] = useState("");
  const [isConnectionOpen, setIsConnectionOpen] = useState(false);
  const [copyFeedback, setCopyFeedback] = useState("");
  const [exitStatus, setExitStatus] = useState<"idle" | "closed" | "error">("idle");
  const connectionChipRef = useRef<HTMLDivElement | null>(null);
  const connected = Boolean(client);

  useEffect(() => {
    const fallbackUrl = typeof window !== "undefined" ? window.location.href : "";
    const fallbackHost = typeof window !== "undefined" ? window.location.host : "";

    setShareUrl(fallbackUrl);
    setShareHost(fallbackHost);

    const loadShareInfo = async () => {
      try {
        const response = await fetch("/api/lobby/share");
        if (!response.ok) {
          throw new Error("Failed to load lobby share info");
        }

        const data = await response.json() as { host?: string; url?: string };
        if (data.url) {
          setShareUrl(data.url);

          try {
            const parsedUrl = new URL(data.url);
            const port = parsedUrl.port;
            setShareHost(port ? `${parsedUrl.hostname}:${port}` : parsedUrl.hostname);
          } catch {
            setShareHost(data.host ?? data.url.replace(/^https?:\/\//, ""));
          }
        }
      } catch (error) {
        console.error("Unable to load lobby share info", error);
      }
    };

    void loadShareInfo();
  }, []);

  const handleCopyHost = async () => {
    if (!shareHost) {
      return;
    }

    try {
      await copyTextToClipboard(shareHost);
      setCopyFeedback("Copied");
      window.setTimeout(() => setCopyFeedback(""), 1400);
    } catch (error) {
      console.error("Unable to copy host info", error);
      setCopyFeedback("Copy failed");
      window.setTimeout(() => setCopyFeedback(""), 1400);
    }
  };

  const toggleMobilePanel = (panel: MobilePanel) => {
    setMobilePanel((current) => (current === panel ? null : panel));
  };

  const handleExit = () => {
    if (!client?.connected) {
      setExitStatus("error");
      return;
    }

    client.publish({ destination: GameConfig.GAME_EXIT, body: "{}" });
    setExitStatus("closed");
  };

  const itemClass = (panel: MobilePanel) =>
    `game-layout__right-item${mobilePanel === panel ? " game-layout__right-item--active" : ""}`;

  useEffect(() => {
    if (!isConnectionOpen) {
      return;
    }

    const handlePointerDown = (event: PointerEvent) => {
      const chip = connectionChipRef.current;
      if (chip && !chip.contains(event.target as Node)) {
        setIsConnectionOpen(false);
      }
    };

    document.addEventListener("pointerdown", handlePointerDown);
    return () => document.removeEventListener("pointerdown", handlePointerDown);
  }, [isConnectionOpen]);

  const tabClass = (panel: MobilePanel) =>
    `game-layout__tab-button${mobilePanel === panel ? " game-layout__tab-button--active" : ""}`;

  return (
      <div className="game-layout">
        <aside className="game-layout__left" aria-label="Player panels">
          <div className="game-layout__left-panels" id="left-panels-anchor">
            <BuildingBankPanel client={client} />
            <div className="game-layout__left-split">
              <ResourcePanel client={client} />
              <DevPanel client={client} />
            </div>
          </div>
        </aside>

        <main className="game-layout__board" aria-label="Catan board">
          <div
            ref={connectionChipRef}
            role="button"
            tabIndex={0}
            className="game-layout__connection-chip"
            aria-label={`Connection status ${connected ? "connected" : "connecting"}`}
            aria-expanded={isConnectionOpen}
            onClick={() => setIsConnectionOpen((current) => !current)}
            onKeyDown={(event) => {
              if (event.key === "Enter" || event.key === " ") {
                event.preventDefault();
                setIsConnectionOpen((current) => !current);
              }
            }}
          >
            <span className={`game-layout__connection-dot${connected ? "" : " game-layout__connection-dot--offline"}`} />
            <span className="game-layout__connection-label">{connected ? "Online" : "Connecting"}</span>
            {isConnectionOpen && (
              <div className="game-layout__connection-popover" onClick={(event) => event.stopPropagation()}>
                <p className="game-layout__connection-title">{connected ? "Connected" : "Connecting"}</p>
                <div className="game-layout__connection-host-row">
                  <div className="game-layout__connection-host" onClick={handleCopyHost}>
                    {shareHost || "Waiting for host info"}
                  </div>
                  <button type="button" className="game-layout__connection-copy" onClick={handleCopyHost}>
                    {copyFeedback || "Copy"}
                  </button>
                </div>
                {shareUrl && (
                  <div className="game-layout__connection-qr">
                    <QRCodeSVG value={shareUrl} size={120} level="M" includeMargin />
                  </div>
                )}
                <button
                  type="button"
                  className={`game-layout__connection-exit${exitStatus === "error" ? " game-layout__connection-exit--error" : ""}`}
                  onClick={handleExit}
                  disabled={exitStatus === "closed"}
                >
                  {exitStatus === "closed" ? "Closed" : "Exit"}
                </button>
              </div>
            )}
          </div>
          <Board client={client} />
        </main>

        {mobilePanel && (
          <div className="game-layout__mobile-backdrop" onClick={() => setMobilePanel(null)} />
        )}

        <aside className="game-layout__right" aria-label="Scoreboard and game log">
          <div className={itemClass("bank")}>
            <BankPanel client={client} />
          </div>
          <div className={itemClass("scoreboard")}>
            <ScoreboardPanel client={client} />
          </div>
          <div className={itemClass("logs")}>
            <LoggerPanel client={client} />
          </div>
        </aside>

        <div className="game-layout__floating-controls" aria-label="Turn controls">
          <div className="game-layout__mobile-tabs" aria-label="Panels">
            <button
              type="button"
              className={tabClass("bank")}
              onClick={() => toggleMobilePanel("bank")}
              aria-label="Bank"
              aria-pressed={mobilePanel === "bank"}
            >
              <BankIcon />
            </button>
            <button
              type="button"
              className={tabClass("scoreboard")}
              onClick={() => toggleMobilePanel("scoreboard")}
              aria-label="Scoreboard"
              aria-pressed={mobilePanel === "scoreboard"}
            >
              <ScoreboardIcon />
            </button>
            <button
              type="button"
              className={tabClass("logs")}
              onClick={() => toggleMobilePanel("logs")}
              aria-label="Logs"
              aria-pressed={mobilePanel === "logs"}
            >
              <LogsIcon />
            </button>
          </div>
          <ControlPanel />
        </div>
      </div>
  );
}
