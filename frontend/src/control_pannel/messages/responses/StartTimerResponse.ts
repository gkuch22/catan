import { AbstractResponse } from './abstract_response'

export const TimerEventType = {
  TIMER_STARTED: 'TIMER_STARTED',
  TIMER_FINISHED: 'TIMER_FINISHED',
} as const

export type TimerEventType =
  (typeof TimerEventType)[keyof typeof TimerEventType]

export class StartTimerResponse extends AbstractResponse {
  eventType!: TimerEventType
  turnPhase!: string
  duration!: number
  startPoint!: number
}