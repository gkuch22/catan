import { AbstractResponse } from './abstract_response'

export type ActionSyncData = {
  actionType?: string
  eligiblePlayerIds?: string[]
  submittedPlayerIds?: string[]
  targetPlayerIds?: string[]
  sourceHouseRow?: number
  sourceHouseCol?: number
}

export type TurnEventSyncData = {
  duration?: number
  startTime?: number
  serverTime?: number
  elapsedTime?: number
  remainingTime?: number
  actionData?: ActionSyncData | null
}

export type DiceRollSyncData = {
  firstDie?: number
  secondDie?: number
  total?: number
  playerColor?: string | null
}

export class GameSyncResponse extends AbstractResponse {
  syncData?: TurnEventSyncData | null
  diceRoll?: DiceRollSyncData | null
}
