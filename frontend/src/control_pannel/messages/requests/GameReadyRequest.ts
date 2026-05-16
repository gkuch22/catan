import { AbstractRequest } from '../../../lobby/LobbyMessages/Requests/AbstractRequest'

export class GameReadyRequest extends AbstractRequest {
  constructor(playerId: string) {
    super(playerId)
  }
}
