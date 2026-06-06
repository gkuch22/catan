export type PlayerStat = {
  id: string
  name: string
  color?: string | null
  visiblePoints: number
  victoryPoints: number
  totalPoints: number
  hasLongestRoad: boolean
  hasLargestArmy: boolean
}
