type TurnSnapshotPayload = {
  currentTurnId?: number | string | null
  turnId?: number | string | null
  currentPlayerId?: number | string | null
  turnPhase?: string | null
  createdAtMs?: number | string | null
}

type StatusPayload = {
  status?: string | null
}

const TURN_DELAY_STATUSES = new Set(['TURN_ID_MISMATCH', 'PHASE_MISMATCH'])
const LATEST_SNAPSHOT_CREATED_AT_KEY = 'latestSnapshotCreatedAtMs'

function hasOwn(payload: TurnSnapshotPayload, key: keyof TurnSnapshotPayload): boolean {
  return Object.prototype.hasOwnProperty.call(payload, key)
}

function getCreatedAtMs(payload: TurnSnapshotPayload): number | null {
  if (payload.createdAtMs == null || payload.createdAtMs === '') {
    return null
  }

  const createdAtMs = Number(payload.createdAtMs)
  return Number.isFinite(createdAtMs) && createdAtMs >= 0 ? createdAtMs : null
}

function isStaleSnapshot(payload: TurnSnapshotPayload): boolean {
  const createdAtMs = getCreatedAtMs(payload)
  if (createdAtMs == null) {
    return false
  }

  const latestCreatedAtMs = Number(localStorage.getItem(LATEST_SNAPSHOT_CREATED_AT_KEY) ?? '-1')
  return Number.isFinite(latestCreatedAtMs) && createdAtMs < latestCreatedAtMs
}

function rememberSnapshotCreatedAt(payload: TurnSnapshotPayload) {
  const createdAtMs = getCreatedAtMs(payload)
  if (createdAtMs == null) {
    return
  }

  const latestCreatedAtMs = Number(localStorage.getItem(LATEST_SNAPSHOT_CREATED_AT_KEY) ?? '-1')
  if (!Number.isFinite(latestCreatedAtMs) || createdAtMs >= latestCreatedAtMs) {
    localStorage.setItem(LATEST_SNAPSHOT_CREATED_AT_KEY, createdAtMs.toString())
  }
}

export function applyTurnSnapshot(payload: TurnSnapshotPayload) {
  if (isStaleSnapshot(payload)) {
    return false
  }

  const rawTurnId = payload.currentTurnId ?? payload.turnId
  const turnId = Number(rawTurnId)

  if (rawTurnId != null && rawTurnId !== '' && Number.isFinite(turnId) && turnId >= 0) {
    localStorage.setItem('turnId', rawTurnId.toString())
  }

  if (payload.currentPlayerId != null && payload.currentPlayerId !== '') {
    localStorage.setItem('currentPlayer', payload.currentPlayerId.toString())
  }

  if (hasOwn(payload, 'turnPhase') && payload.turnPhase != null && payload.turnPhase !== '') {
    localStorage.setItem('turnPhase', payload.turnPhase)
  }

  rememberSnapshotCreatedAt(payload)
  return true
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
