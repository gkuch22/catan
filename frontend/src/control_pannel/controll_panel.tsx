import './controll_panel.css';
import * as GameConfig from './GameConfig.ts'
import { useEffect, useRef } from 'react';
import { GameSocket, type GameEvent } from './socket.ts';
import { AbstractRequest } from '../lobby/LobbyMessages/Requests/AbstractRequest.ts';
import { EventOrganizer } from './event_orginizer.ts';
import { GameEventType } from './socket.ts'
import type { NextEventResponse } from './messages/responses/NextEventResponse.ts';
import { NextEventRequest } from './messages/requests/NextEventRequest.ts';
import { TurnEventType } from './messages/requests/NextEventRequest.ts';

// create enum based on this java code
export const FinishTurnResponseType = {
    OK: "OK",
    VERSION_MISMATCH: "VERSION_MISMATCH",
    NOT_YOUR_TURN: "NOT_YOUR_TURN"
} as const

export type FinishTurnResponseType =
  (typeof FinishTurnResponseType)[keyof typeof FinishTurnResponseType]


export default function ControlPanel() {
    const publish = (destination: string, body: AbstractRequest) => {
        if (gameSocketRef.current?.publish(destination, body)) {
          return true
        }
        return false
      }


    const gameSocketRef = useRef<GameSocket | null>(null);


    const eventOrganizerRef = useRef(
        new EventOrganizer({
            [GameEventType.TURN_ADVANCED] : (event:NextEventResponse) => {
                console.log('Turn finished event received:', event)
                // You can add additional logic here to update the UI or state based on the event        
                localStorage.setItem('version', event.newVersion.toString())
                localStorage.setItem('currentPlayer', event.nextPlayerId.toString())
                
                
                if (event.status.toLocaleLowerCase() === FinishTurnResponseType.VERSION_MISMATCH.toLocaleLowerCase()) {
                  // reload a page to get the latest game state from the server
                  console.log('Version mismatch, reloading page to get latest game state')
                  window.location.reload()
                }else if (event.status.toLocaleLowerCase() === FinishTurnResponseType.NOT_YOUR_TURN.toLocaleLowerCase()) {
                
                }else if (event.status.toLocaleLowerCase() === FinishTurnResponseType.OK.toLocaleLowerCase()) {
                  console.log('Turn finished successfully, updated version and current player')
                  // const playerId = localStorage.getItem('playerId') ?? ''
                  // const version = localStorage.getItem('version') ?? '0'
                  // publish(GameConfig.GAME_NEXT_EVENT, new NextEventRequest(playerId, version as unknown as number))
                }
            }
        })
    )


    useEffect(() => {
        gameSocketRef.current = new GameSocket();
        gameSocketRef.current.connect({
            onConnected: () => console.log('Game socket connected'),
            onDisconnected: () => console.log('Game socket disconnected'),
            onStatus: (status) => console.log('Game socket status:', status),
            onEvent: (event: GameEvent) => {
                eventOrganizerRef.current.handle(event)
            }
        });

        return () => {
            gameSocketRef.current?.disconnect();
        };
    }, []);

    const handleNextMove = () => {
        const playerId = localStorage.getItem('playerId') ?? '';
        const version = localStorage.getItem('version') ?? '';
        console.log('Finish turn clicked, playerId:', playerId, 'version:', version);
        publish(GameConfig.GAME_NEXT_EVENT, new NextEventRequest(playerId, version as unknown as number, TurnEventType.START_TIMER));
    }

  return (
    <div className="control-panel-footer">
      <button
        className="control-panel-button"
        onClick={handleNextMove}
      >
        Finish Turn
      </button>
    </div>
  );
}