import type { AssessmentGoal } from '../types/assessment'

export function assessmentGoal(value: string | null): AssessmentGoal {
  return value === 'STRENGTH' || value === 'HYPERTROPHY' ? value : 'GENERAL_FITNESS'
}

export function assessmentPath(id: string, goal: AssessmentGoal): string {
  return `/api/plans/${encodeURIComponent(id)}/assessment?${new URLSearchParams({ goal })}`
}

export function countLabel(value: number): string {
  return Number.isSafeInteger(value) ? new Intl.NumberFormat('pl-PL').format(value) : 'Poza zakresem zapisu'
}
