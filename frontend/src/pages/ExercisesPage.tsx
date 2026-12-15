import type { FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { Search } from 'lucide-react'
import { PageHeader } from '@/components/layout/PageHeader'
import { ExercisePreview } from '@/components/exercises/ExercisePreview'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { ResourceStatus } from '@/components/ui/resource-status'
import { useApiResource } from '@/hooks/use-api-resource'
import { exerciseListPath, exerciseSearchParams } from '@/lib/workout-filters'
import { exerciseTypeLabels, muscleGroupLabels, type Exercise } from '@/types/workout'

const selectClass = 'h-11 w-full min-w-0 rounded-lg border bg-card px-3 text-base focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring md:text-sm'

export function ExercisesPage() {
  const [params, setParams] = useSearchParams()
  const filters = { q: params.get('q') || '', muscleGroup: params.get('muscleGroup') || '', type: params.get('type') || '' }
  const { data, loading, error, reload } = useApiResource<Exercise[]>(exerciseListPath(filters))
  const filtered = Boolean(filters.q.trim() || filters.muscleGroup || filters.type)
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setParams(exerciseSearchParams({ q: String(form.get('q') || ''), muscleGroup: String(form.get('muscleGroup') || ''), type: String(form.get('type') || '') }))
  }
  return <div className="space-y-7">
    <PageHeader title="Baza ćwiczeń" description="Fazy ruchu, pracujące mięśnie i instrukcje wykonania. Wybierz ćwiczenie, aby zobaczyć szczegóły." />
    <form key={params.toString()} onSubmit={submit} className="border-y py-5" aria-label="Filtry ćwiczeń">
      <div className="grid grid-cols-2 items-end gap-4 lg:grid-cols-[1.4fr_1fr_1fr_auto]">
        <div className="col-span-2 space-y-2 lg:col-span-1"><Label htmlFor="exercise-search">Nazwa ćwiczenia</Label><div className="relative"><Search size={16} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground" aria-hidden="true" /><Input id="exercise-search" name="q" type="search" maxLength={160} defaultValue={filters.q} placeholder="Np. pompki, przysiad" className="pl-9" /></div></div>
        <div className="space-y-2"><Label htmlFor="exercise-muscle">Partia mięśniowa</Label><select id="exercise-muscle" name="muscleGroup" defaultValue={filters.muscleGroup} className={selectClass}><option value="">Wszystkie partie</option>{Object.entries(muscleGroupLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></div>
        <div className="space-y-2"><Label htmlFor="exercise-type">Typ ćwiczenia</Label><select id="exercise-type" name="type" defaultValue={filters.type} className={selectClass}><option value="">Wszystkie typy</option>{Object.entries(exerciseTypeLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></div>
        <Button type="submit" className="col-span-2 lg:col-span-1">Filtruj</Button>
      </div>
      {filtered && <Button type="button" variant="ghost" size="sm" className="mt-3" onClick={() => setParams({})}>Wyczyść filtry</Button>}
    </form>
    <ResourceStatus loading={loading} error={error} onRetry={reload} label="Wczytywanie ćwiczeń…" />
    {!loading && !error && data && <>
      <p role="status" className="text-xs text-muted-foreground">Liczba wyników: <span className="font-medium text-foreground">{data.length}</span></p>
      {data.length === 0 ? <div className="space-y-3 border-b py-10"><h2 className="font-semibold">Brak pasujących ćwiczeń</h2><p className="text-sm text-muted-foreground">Zmień nazwę lub wybierz inne filtry.</p>{filtered && <Button variant="outline" onClick={() => setParams({})}>Pokaż wszystkie ćwiczenia</Button>}</div> :
        <ul className="grid gap-x-6 gap-y-8 sm:grid-cols-2 xl:grid-cols-3">{data.map((exercise) => <li key={exercise.id} className="min-w-0"><Link to={`/cwiczenia/${exercise.id}`} aria-label={exercise.name} className="group block"><ExercisePreview exercise={exercise} className="rounded-sm" /><div className="mt-3"><h2 className="text-sm font-semibold leading-6 group-hover:underline group-hover:underline-offset-4">{exercise.name}</h2><p className="mt-1 text-[11px] leading-5 text-muted-foreground">{muscleGroupLabels[exercise.muscleGroup]} <span className="mx-1.5">/</span>{exerciseTypeLabels[exercise.type]}</p></div></Link></li>)}</ul>}
    </>}
  </div>
}
