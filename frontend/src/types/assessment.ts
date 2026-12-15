import type { Exercise, MuscleGroup } from './workout'

export type AssessmentGoal = 'GENERAL_FITNESS' | 'STRENGTH' | 'HYPERTROPHY'
export const assessmentGoals: Record<AssessmentGoal, { label: string; description: string }> = {
  GENERAL_FITNESS: { label: 'Ogólna sprawność', description: 'Różnorodny ruch i równomierna praca nad całym ciałem.' },
  STRENGTH: { label: 'Rozwój siły', description: 'Większy nacisk na krótsze serie i ćwiczenia główne.' },
  HYPERTROPHY: { label: 'Rozbudowa mięśni', description: 'Kontrola liczby serii, doboru ruchów i zakresów powtórzeń.' },
}
export interface AssessmentFinding {
  code: string; severity: 'INFO' | 'SUGGESTION' | 'WARNING'; title: string; description: string;
  observed: string; target: string; dayId: number | null; exerciseIds: number[]; suggestedExercises: Exercise[]
}
export interface PlanAssessment {
  algorithmVersion: string; goal: AssessmentGoal; scope: 'PLAN_CYCLE'; score: number; maxScore: number;
  summary: string; assumptions: string[];
  totals: { days: number; exerciseEntries: number; distinctExercises: number; sets: number; reps: number; externalLoadVolume: number };
  components: { code: string; title: string; score: number; maxScore: number; explanation: string }[];
  muscleGroups: { muscleGroup: MuscleGroup; sets: number; days: number; exerciseEntries: number }[];
  days: { dayId: number; dayIndex: number; name: string; exerciseEntries: number; sets: number; reps: number; externalLoadVolume: number }[];
  movementBalance: { pushSets: number; pullSets: number; otherSets: number; unknownSets: number };
  findings: AssessmentFinding[]
}
