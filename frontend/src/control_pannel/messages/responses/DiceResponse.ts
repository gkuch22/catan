import { AbstractResponse } from './abstract_response'

export class DiceResponse extends AbstractResponse {
  firstDie!: number
  secondDie!: number
  total!: number
  playerColor!: string
}
