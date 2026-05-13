import { AbstractResponse } from "./AbstractResponse.ts"
import type { PlayerLobbyState } from "../../LobbySocket.ts"

export class PageOpenResponse extends AbstractResponse {
    players!: PlayerLobbyState[]
    currentPlayer!: PlayerLobbyState
}