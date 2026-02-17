export interface SignalRecord {
  id: string
  name?: string
  rssi: number
  timestamp: number
}

export interface SessionStat {
  count: number
  max: number
  min: number
  sum: number
  avg: number
  name: string
}

export interface SessionHistory {
  startedAt: number | null
  endedAt: number
  beaconCount: number
  totalRecords: number
  signalRecords: SignalRecord[]
  stats: Record<string, SessionStat>
}
