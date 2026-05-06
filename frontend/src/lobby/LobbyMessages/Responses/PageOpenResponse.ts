import { AbstractResponse } from "./AbstractResponse.ts"
import type { Player } from "../../LobbySocket.ts"

export class PageOpenResponse extends AbstractResponse {
    players: Player[]
    currentPlayer: Player
}