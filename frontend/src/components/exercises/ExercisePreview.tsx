import { useState } from 'react'
import { exerciseGuideKey, exerciseIllustrationPath } from '@/lib/exercise-guides'
import { cn } from '@/lib/utils'
import type { Exercise, ExerciseGuide } from '@/types/workout'

export type ExercisePreviewProps = {
  exercise: Exercise
  guide?: ExerciseGuide | null
  className?: string
}

/** Load the small instruction sheet without cropping any phase or muscle. */
export function ExercisePreview({ exercise, guide = exercise.guide, className }: ExercisePreviewProps) {
  const [failed, setFailed] = useState(false)
  const key = exerciseGuideKey(exercise, guide)
  const src = key ? exerciseIllustrationPath(key, 'thumbnail') : null
  return <div className={cn('flex aspect-[3/2] items-center justify-center overflow-hidden border border-[#e7e8e2] bg-white', className)}>
    {src && !failed ? <img src={src} width={640} height={427} alt="" loading="lazy" decoding="async" onError={() => setFailed(true)} className="h-full w-full object-contain transition-opacity group-hover:opacity-95" />
      : <p className="px-5 text-center text-xs text-muted-foreground">Ilustracja tego ćwiczenia nie jest jeszcze dostępna.</p>}
  </div>
}
