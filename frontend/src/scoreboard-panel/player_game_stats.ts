export type PlayerGameStat = {
  id: string
  name: string
  color?: string | null
  visiblePoints: number
  victoryPoints: number
  totalPoints: number
  hasLongestRoad: boolean
  hasLargestArmy: boolean
  unusedDevCards: number
  usedKnights: number
  longestRoad: number
  currentTurn: boolean
  achievements: string[]
}
