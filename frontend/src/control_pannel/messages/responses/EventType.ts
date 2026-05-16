export const EventType = {
  TURN_ADVANCED: 'TURN_ADVANCED',
  TIMER_STARTED: 'TIMER_STARTED',
  TIMER_FINISHED: 'TIMER_FINISHED',
  DICE_ROLLED: 'DICE_ROLLED',
  DICE_TOBE_ROLLED: 'DICE_TOBE_ROLLED',
} as const

export type EventType =
  (typeof EventType)[keyof typeof EventType]