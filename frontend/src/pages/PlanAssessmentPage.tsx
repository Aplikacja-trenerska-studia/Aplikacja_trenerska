import { Link, useParams, useSearchParams } from 'react-router-dom'
import { ArrowLeft, ArrowUpRight, Check, ChevronRight, CircleAlert, Info, Lightbulb, Pencil, Target } from 'lucide-react'
import { PageHeader } from '@/components/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { ResourceStatus } from '@/components/ui/resource-status'
import { useApiResource } from '@/hooks/use-api-resource'
import { assessmentGoal, assessmentPath, countLabel } from '@/lib/assessment'
import { assessmentGoals, type AssessmentFinding, type AssessmentGoal, type PlanAssessment } from '@/types/assessment'
import { muscleGroupLabels, type WorkoutPlan } from '@/types/workout'

const severity = {
  WARNING: { label: 'Do poprawy', Icon: CircleAlert, className: 'text-[#805315]' },
  SUGGESTION: { label: 'Warto rozważyć', Icon: Lightbulb, className: 'text-primary' },
  INFO: { label: 'Informacja', Icon: Info, className: 'text-muted-foreground' },
}

export function PlanAssessmentPage() {
  const { id = '' } = useParams()
  const [params, setParams] = useSearchParams()
  const goal = assessmentGoal(params.get('cel'))
  const result = useApiResource<PlanAssessment>(assessmentPath(id, goal))
  const plan = useApiResource<WorkoutPlan>(`/api/plans/${encodeURIComponent(id)}`)
  const data = result.data
  const improvementCount = data?.findings.filter((finding) => finding.severity !== 'INFO').length || 0
  return <div className="space-y-7">
    <Link to={`/plany/${encodeURIComponent(id)}`} className="inline-flex min-h-11 items-center gap-2 text-sm font-semibold text-primary"><ArrowLeft size={16} aria-hidden="true" />Wróć do planu</Link>
    <PageHeader title="Ocena planu" description={plan.data ? plan.data.name : 'Sprawdź strukturę planu i wybierz, nad czym chcesz pracować.'} action={<Button asChild variant="outline"><Link to={`/plany/${encodeURIComponent(id)}/edytuj`}><Pencil size={15} aria-hidden="true" />Edytuj plan</Link></Button>} />
    <fieldset className="space-y-3"><legend className="mb-3 text-sm font-medium">Cel planu</legend><div className="md:hidden"><select aria-label="Cel oceny planu" className="h-11 w-full rounded-lg border bg-card px-3 text-sm" value={goal} onChange={(event) => setParams({ cel: event.target.value })}>{Object.entries(assessmentGoals).map(([key, item]) => <option key={key} value={key}>{item.label}</option>)}</select></div><div className="hidden flex-wrap gap-2 md:flex">{(Object.entries(assessmentGoals) as [AssessmentGoal, typeof assessmentGoals[AssessmentGoal]][]).map(([key, item]) => <button key={key} type="button" aria-pressed={goal === key} onClick={() => setParams({ cel: key })} className={`min-h-11 rounded-lg border px-4 py-2 text-sm focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-primary ${goal === key ? 'border-primary bg-primary text-white' : 'bg-card hover:border-primary/40'}`}>{item.label}</button>)}</div><p className="text-xs leading-6 text-muted-foreground">{assessmentGoals[goal].description}</p></fieldset>
    <ResourceStatus loading={result.loading} error={result.error} onRetry={result.reload} label="Analizowanie struktury planu…" />
    {!result.loading && !result.error && data && <>
      <section className="grid items-start gap-6 border-y py-6 sm:grid-cols-[auto_1fr]" aria-labelledby="assessment-result">
        <p className="whitespace-nowrap"><span className="text-5xl font-semibold tracking-tight">{data.score}</span><span className="ml-2 text-base text-muted-foreground">/ {data.maxScore}</span></p>
        <div><h2 id="assessment-result" className="text-base font-semibold">{assessmentGoals[data.goal].label}</h2><p className="mt-2 max-w-2xl text-sm leading-7 text-muted-foreground">{data.summary}</p><p className="mt-2 text-xs leading-6 text-muted-foreground">Każdy dzień liczymy jeden raz jako cykl planu. Częstotliwość w tygodniu ustalasz w kalendarzu.</p></div>
      </section>
      <dl className="grid grid-cols-2 gap-y-4 border-b pb-6 sm:grid-cols-4">{[
        { label: 'Dni w cyklu', value: countLabel(data.totals.days) },
        { label: 'Różne ćwiczenia', value: countLabel(data.totals.distinctExercises) },
        { label: 'Serie w cyklu', value: countLabel(data.totals.sets) },
        { label: 'Propozycje zmian', value: countLabel(improvementCount) },
      ].map(({ label, value }) => <div key={label} className="border-l px-4 odd:border-l-0 odd:pl-0 sm:odd:border-l sm:odd:pl-4 sm:first:border-l-0 sm:first:pl-0"><dt className="text-xs text-muted-foreground">{label}</dt><dd className="mt-3 text-2xl font-semibold tracking-tight">{value}</dd></div>)}</dl>
      <div className="grid items-start gap-6 xl:grid-cols-[1.15fr_1fr]">
        <section className="space-y-4" aria-labelledby="assessment-findings"><div className="flex items-center justify-between"><h2 id="assessment-findings" className="text-lg font-semibold">Co warto dopracować</h2><span className="text-xs text-muted-foreground">{data.findings.length} wskazówek</span></div>{data.findings.length ? data.findings.map((finding, index) => <FindingCard key={`${finding.code}:${finding.dayId}:${index}`} finding={finding} planId={id} />) : <Card><CardContent className="flex gap-3 pt-6"><Check className="shrink-0 text-primary" size={21} /><p className="text-sm leading-7 text-muted-foreground">Plan spełnia sprawdzane reguły. Obserwuj wykonanie treningów i dostosowuj go do swoich wyników.</p></CardContent></Card>}</section>
        <div className="space-y-6"><Card><CardHeader><CardTitle className="text-lg">Skąd ten wynik?</CardTitle></CardHeader><CardContent className="space-y-5">{data.components.map((component) => <div key={component.code}><div className="flex items-center justify-between gap-3 text-sm"><h3 className="font-semibold">{component.title}</h3><span className="shrink-0 font-semibold tabular-nums text-primary">{component.score}<span className="font-normal text-muted-foreground"> / {component.maxScore}</span></span></div><div className="my-2.5 h-1.5 overflow-hidden rounded-full bg-muted" aria-hidden="true"><div className="h-full rounded-full bg-primary" style={{ width: `${component.score / component.maxScore * 100}%` }} /></div><p className="text-xs leading-6 text-muted-foreground">{component.explanation}</p></div>)}</CardContent></Card>
          <Card><CardHeader><CardTitle className="text-lg">Wypychanie i przyciąganie</CardTitle></CardHeader><CardContent><dl className="grid grid-cols-2 gap-3"><div className="rounded-xl bg-muted p-4"><dt className="text-xs text-muted-foreground">Wypychanie</dt><dd className="mt-2 text-xl font-semibold">{countLabel(data.movementBalance.pushSets)} <span className="text-xs font-normal">serii</span></dd></div><div className="rounded-xl bg-muted p-4"><dt className="text-xs text-muted-foreground">Przyciąganie</dt><dd className="mt-2 text-xl font-semibold">{countLabel(data.movementBalance.pullSets)} <span className="text-xs font-normal">serii</span></dd></div></dl><p className="mt-4 text-xs leading-6 text-muted-foreground">Porównujemy rozpoznane ruchy wielostawowe górnej części ciała. Pozostałe ruchy: {countLabel(data.movementBalance.otherSets)} serii. Bez klasyfikacji: {countLabel(data.movementBalance.unknownSets)} serii.</p></CardContent></Card>
        </div>
      </div>
      <Card><CardHeader><CardTitle className="flex items-center gap-2 text-lg"><Target size={19} className="text-primary" aria-hidden="true" />Jak rozkładają się serie?</CardTitle><p className="text-xs leading-6 text-muted-foreground">Główna partia każdego ćwiczenia, jeden pełny cykl. Ćwiczenia wielostawowe angażują też mięśnie pomocnicze, których tu nie doliczamy.</p></CardHeader><CardContent><dl className="grid gap-x-8 gap-y-4 sm:grid-cols-2 xl:grid-cols-3">{data.muscleGroups.map((group) => { const max = Math.max(1, ...data.muscleGroups.map((item) => item.sets)); return <div key={group.muscleGroup}><div className="flex items-center justify-between gap-3 text-xs"><dt>{muscleGroupLabels[group.muscleGroup]}</dt><dd className="font-semibold tabular-nums">{countLabel(group.sets)} serii</dd></div><div className="mt-2 h-1.5 overflow-hidden rounded-full bg-muted" aria-hidden="true"><div className={`h-full rounded-full ${group.sets ? 'bg-primary' : 'bg-border'}`} style={{ width: `${group.sets / max * 100}%` }} /></div></div> })}</dl></CardContent></Card>
      <Card><CardHeader><CardTitle className="text-lg">Dni planu</CardTitle></CardHeader><CardContent><div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">{data.days.map((day) => <div key={day.dayId} className="rounded-xl border p-4"><p className="eyebrow">Dzień {day.dayIndex + 1}</p><h3 className="mt-2 text-sm font-semibold">{day.name}</h3><p className="mt-3 text-xs text-muted-foreground">{countLabel(day.exerciseEntries)} pozycji · {countLabel(day.sets)} serii · {countLabel(day.reps)} powtórzeń</p></div>)}</div></CardContent></Card>
      <details className="rounded-2xl border bg-card p-5"><summary className="min-h-7 cursor-pointer text-sm font-semibold">Założenia i ograniczenia oceny</summary><ul className="mt-4 list-disc space-y-2 pl-5 text-xs leading-6 text-muted-foreground">{data.assumptions.map((assumption) => <li key={assumption}>{assumption}</li>)}</ul><p className="mt-4 text-xs text-muted-foreground">Wersja reguł: {data.algorithmVersion}. Wybrany cel: {assessmentGoals[data.goal].label}.</p></details>
    </>}
  </div>
}

function FindingCard({ finding, planId }: { finding: AssessmentFinding; planId: string }) {
  const style = severity[finding.severity]
  return <article className="border-b py-5"><div className="flex items-start gap-3"><style.Icon size={17} className={`mt-0.5 shrink-0 ${style.className}`} aria-hidden="true" /><div className="min-w-0 flex-1"><p className={`mb-2 text-xs font-medium ${style.className}`}>{style.label}</p><h3 className="text-sm font-semibold text-foreground">{finding.title}</h3><p className="mt-2 text-xs leading-6 text-muted-foreground">{finding.description}</p><details className="mt-3"><summary className="min-h-9 cursor-pointer text-xs font-semibold text-primary">Szczegóły i propozycje zmian</summary>{(finding.observed || finding.target) && <dl className="mt-4 space-y-2 text-xs">{finding.observed && <div><dt className="font-semibold text-foreground">W planie</dt><dd className="mt-1 leading-5 text-muted-foreground">{finding.observed}</dd></div>}{finding.target && <div><dt className="font-semibold text-foreground">Propozycja</dt><dd className="mt-1 leading-5 text-muted-foreground">{finding.target}</dd></div>}</dl>}{finding.suggestedExercises.length > 0 && <div className="mt-4 space-y-2"><p className="text-[.65rem] font-semibold text-foreground">Ćwiczenia do rozważenia</p>{finding.suggestedExercises.map((exercise) => <Link key={exercise.id} to={`/cwiczenia/${exercise.id}`} className="flex min-h-10 items-center justify-between gap-2 border-b py-2 text-xs text-primary hover:underline hover:underline-offset-4">{exercise.name}<ArrowUpRight size={14} className="shrink-0" aria-hidden="true" /></Link>)}</div>}<Link to={`/plany/${encodeURIComponent(planId)}/edytuj`} className="mt-3 inline-flex min-h-11 items-center gap-1 text-xs font-semibold text-primary">Przejdź do edycji<ChevronRight size={14} aria-hidden="true" /></Link></details></div></div></article>
}
