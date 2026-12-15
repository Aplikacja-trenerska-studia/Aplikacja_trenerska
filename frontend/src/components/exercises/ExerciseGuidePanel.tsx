import { useState } from 'react'
import { ArrowUpRight, ChevronDown } from 'lucide-react'
import { exerciseGuideKey, exerciseIllustration, exerciseIllustrationPath, movementPatternLabels } from '@/lib/exercise-guides'
import type { Exercise } from '@/types/workout'

function GuideContent({ exercise }: { exercise: Exercise }) {
  const guide = exercise.guide
  const key = exerciseGuideKey(exercise, guide)
  const illustration = key ? exerciseIllustration(key) : null
  const [failed, setFailed] = useState(false)
  if (!guide || !key || !illustration) return <p className="text-sm leading-7 text-muted-foreground">{exercise.description || 'Instrukcja tego ćwiczenia nie jest jeszcze dostępna.'}</p>
  const src = exerciseIllustrationPath(key)!
  return <div className="space-y-7">
    <figure>
      {!failed ? <img src={src} width={1536} height={1024} alt={`Ilustracja ćwiczenia: ${exercise.name}. Kolejne fazy ruchu z zaznaczonymi mięśniami.`} onError={() => setFailed(true)} className="aspect-[3/2] w-full border bg-white object-contain" loading="lazy" decoding="async" />
        : <div className="flex min-h-40 items-center justify-center bg-muted p-5 text-sm text-muted-foreground">Ilustracja nie została wczytana. Instrukcja jest dostępna poniżej.</div>}
      <figcaption className="mt-4 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2"><p className="text-xs font-semibold">Fazy ruchu</p><a href={src} target="_blank" rel="noopener noreferrer" className="inline-flex min-h-9 items-center gap-1 text-xs text-primary">Powiększ ilustrację<ArrowUpRight size={13} aria-hidden="true" /><span className="sr-only"> — otwiera nową kartę</span></a></div>
        <ol aria-label={`Fazy ruchu: ${exercise.name}`} className="flex flex-wrap gap-x-6 gap-y-2 text-xs leading-6 text-muted-foreground">{illustration.phaseLabels.map((label, index) => <li key={label}><span className="mr-1.5 font-semibold text-foreground">{index + 1}.</span>{label}</li>)}</ol>
        <dl aria-label="Zaangażowane mięśnie" className="grid gap-3 border-y py-4 text-xs leading-6 sm:grid-cols-2">
          <div><dt className="flex items-center gap-2 font-semibold"><span className="size-2.5 shrink-0 rounded-sm bg-[#e87532]" aria-hidden="true" />Mięśnie główne</dt><dd className="mt-1 text-muted-foreground">{illustration.primaryMuscles.join(', ')}</dd></div>
          {illustration.secondaryMuscles.length > 0 && <div><dt className="flex items-center gap-2 font-semibold"><span className="size-2.5 shrink-0 rounded-sm border border-[#d6a177] bg-[#f5bf91]" aria-hidden="true" />Pomocniczo i stabilizacja</dt><dd className="mt-1 text-muted-foreground">{illustration.secondaryMuscles.join(', ')}</dd></div>}
        </dl>
      </figcaption>
    </figure>
    <div className="grid gap-7 lg:grid-cols-[1.4fr_1fr]">
      <section aria-label={`Wykonanie ćwiczenia: ${exercise.name}`}><h3 className="mb-4 text-base font-semibold">Wykonanie</h3><ol className="ml-4 list-decimal space-y-3 pl-1 text-sm leading-7 marker:text-muted-foreground">{guide.instructions.map((step) => <li key={step} className="pl-2">{step}</li>)}</ol></section>
      <aside className="space-y-5 border-t pt-5 lg:border-l lg:border-t-0 lg:pl-6 lg:pt-0"><div><h3 className="mb-3 text-sm font-semibold">Na co zwrócić uwagę</h3><ul className="space-y-3 text-sm leading-7 text-muted-foreground">{guide.tips.map((tip) => <li key={tip}>{tip}</li>)}</ul></div><dl className="space-y-3 border-t pt-4 text-xs leading-6"><div><dt className="font-semibold">Sprzęt</dt><dd className="text-muted-foreground">{guide.equipment.length ? guide.equipment.join(', ') : 'Bez dodatkowego sprzętu'}</dd></div><div><dt className="font-semibold">Rodzaj ruchu</dt><dd className="text-muted-foreground">{movementPatternLabels[guide.movementPattern] || guide.movementPattern}</dd></div></dl></aside>
    </div>
  </div>
}

export function ExerciseGuidePanel({ exercise, compact = false }: { exercise: Exercise; compact?: boolean }) {
  const [open, setOpen] = useState(false)
  if (!compact) return <GuideContent key={exercise.id} exercise={exercise} />
  return <details className="group border-t" onToggle={(event) => setOpen(event.currentTarget.open)}>
    <summary className="flex min-h-11 cursor-pointer list-none items-center justify-between gap-3 py-3 text-xs font-medium text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring">Ilustracja i instrukcja<ChevronDown size={15} aria-hidden="true" className="transition-transform group-open:rotate-180" /></summary>
    {open && <div className="pb-5 pt-2"><GuideContent key={exercise.id} exercise={exercise} /></div>}
  </details>
}
