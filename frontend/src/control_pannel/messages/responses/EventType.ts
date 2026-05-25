export const EventType = {
  TURN_ADVANCED: 'TURN_ADVANCED',
  TIMER_STARTED: 'TIMER_STARTED',
  TIMER_FINISHED: 'TIMER_FINISHED',
  DICE_ROLLED: 'DICE_ROLLED',
  DICE_TOBE_ROLLED: 'DICE_TOBE_ROLLED',
  HOUSE_TOBE_SETUP: 'HOUSE_TOBE_SETUP'
} as const

export type EventType =
  (typeof EventType)[keyof typeof EventType]