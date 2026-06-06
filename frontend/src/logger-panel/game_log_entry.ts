export type GameLogEntry = {
  sequence: number
  id: string
  type: string
  message: string
  createdAtMs: number
  turnId: number
  playerId?: string | null
  playerName?: string | null
  playerColor?: string | null
}
