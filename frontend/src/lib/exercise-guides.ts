import { exerciseGuideIndex } from './exercise-guide-index.ts'
import type { Exercise, ExerciseGuide } from '../types/workout'

/** Identity includes all three catalog fields; a similar name is never a match. */
export function exerciseGuideKey(exercise: Pick<Exercise, 'name' | 'muscleGroup' | 'type'>, guide?: ExerciseGuide | null): string | null {
  const entry = exerciseGuideIndex.find((item) => item.name === exercise.name && item.type === exercise.type && item.muscleGroup === exercise.muscleGroup)
  if (!entry || (guide && guide.key !== entry.key)) return null
  return entry.key
}

export function exerciseIllustration(key: string) {
  return exerciseGuideIndex.find((entry) => entry.key === key) || null
}

export function exerciseIllustrationPath(key: string, size: 'detail' | 'thumbnail' = 'detail'): string | null {
  if (!exerciseGuideIndex.some((entry) => entry.key === key)) return null
  return `/exercise-illustrations/${key}${size === 'thumbnail' ? '-thumb' : ''}.webp`
}

export const movementPatternLabels: Record<string, string> = {
  HORIZONTAL_PUSH: 'Wypychanie poziome', HORIZONTAL_PULL: 'Przyciąganie poziome',
  VERTICAL_PUSH: 'Wypychanie pionowe', VERTICAL_PULL: 'Przyciąganie pionowe',
  SHOULDER_ISOLATION: 'Odwodzenie ramion', ELBOW_FLEXION: 'Zginanie łokcia',
  ELBOW_EXTENSION: 'Prostowanie łokcia', WRIST_FLEXION: 'Zginanie nadgarstka',
  WRIST_EXTENSION: 'Prostowanie nadgarstka', GRIP: 'Praca chwytu',
  KNEE_DOMINANT: 'Ruch z dominacją kolana', HIP_HINGE: 'Zgięcie w biodrach',
  KNEE_FLEXION: 'Zginanie kolana', HIP_EXTENSION: 'Prostowanie biodra',
  CALF_RAISE: 'Wspięcie na palce', CORE_FLEXION: 'Zginanie tułowia',
  CORE_STABILITY: 'Stabilizacja tułowia', FULL_BODY: 'Ruch całego ciała',
}
