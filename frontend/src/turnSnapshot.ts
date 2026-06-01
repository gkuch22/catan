type TurnSnapshotPayload = {
  currentTurnId?: number | string | null
  turnId?: number | string | null
  currentPlayerId?: number | string | null
  turnPhase?: string | null
}

type StatusPayload = {
  status?: string | null
}

const TURN_DELAY_STATUSES = new Set(['TURN_ID_MISMATCH', 'PHASE_MISMATCH'])

function hasOwn(payload: TurnSnapshotPayload, key: keyof TurnSnapshotPayload): boolean {
  return Object.prototype.hasOwnProperty.call(payload, key)
}

export function applyTurnSnapshot(payload: TurnSnapshotPayload) {
  const rawTurnId = payload.currentTurnId ?? payload.turnId

  if (rawTurnId != null && rawTurnId !== '') {
    localStorage.setItem('turnId', rawTurnId.toString())
  }

  if (payload.currentPlayerId != null && payload.currentPlayerId !== '') {
    localStorage.setItem('currentPlayer', payload.currentPlayerId.toString())
  }

  if (hasOwn(payload, 'turnPhase')) {
    if (payload.turnPhase != null && payload.turnPhase !== '') {
      localStorage.setItem('turnPhase', payload.turnPhase)
    } else {
      localStorage.removeItem('turnPhase')
    }
  }
}

export function getTurnRequestMetadata() {
  return {
    turnId: Number(localStorage.getItem('turnId') ?? '-1'),
    turnPhase: localStorage.getItem('turnPhase'),
  }
}

export function isTurnDelayResponse(payload: StatusPayload): boolean {
  return TURN_DELAY_STATUSES.has((payload.status ?? '').toUpperCase())
}

export function reloadOnTurnDelay(payload: StatusPayload & TurnSnapshotPayload): boolean {
  if (!isTurnDelayResponse(payload)) {
    return false
  }

  window.location.reload()
  return true
}
