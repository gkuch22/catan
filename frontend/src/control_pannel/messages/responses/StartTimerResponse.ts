import { AbstractResponse } from './abstract_response'

export class StartTimerResponse extends AbstractResponse {
  duration!: number
  startPoint!: number
}