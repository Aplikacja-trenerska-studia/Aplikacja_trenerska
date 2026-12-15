import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, ArrowUpRight } from 'lucide-react'
import { PageHeader } from '@/components/layout/PageHeader'
import { ExerciseGuidePanel } from '@/components/exercises/ExerciseGuidePanel'
import { Button } from '@/components/ui/button'
import { ResourceStatus } from '@/components/ui/resource-status'
import { useApiResource } from '@/hooks/use-api-resource'
import { exerciseTypeLabels, muscleGroupLabels, type Exercise } from '@/types/workout'

export function ExerciseDetailsPage() {
  const { id } = useParams()
  const { data: exercise, loading, error, reload } = useApiResource<Exercise>(`/api/exercises/${encodeURIComponent(id || '')}`)
  return <div className="space-y-6">
    <Link to="/cwiczenia" className="inline-flex min-h-11 items-center gap-2 text-sm font-medium text-primary"><ArrowLeft size={16} aria-hidden="true" />Baza ćwiczeń</Link>
    <ResourceStatus loading={loading} error={error} onRetry={reload} label="Wczytywanie ćwiczenia…" />
    {!loading && !error && exercise && <>
      <PageHeader eyebrow={`${muscleGroupLabels[exercise.muscleGroup]} · ${exerciseTypeLabels[exercise.type]}`} title={exercise.name} description={exercise.description || 'Sprzęt i instrukcja wykonania.'} />
      <ExerciseGuidePanel exercise={exercise} />
      <div className="flex flex-wrap items-center justify-between gap-4 border-t py-5"><div><h2 className="text-sm font-semibold">Dodaj ćwiczenia do własnego planu</h2><p className="mt-1 text-xs text-muted-foreground">W kreatorze wybierzesz dni, serie i powtórzenia.</p></div><Button asChild variant="outline"><Link to="/plany/nowy">Utwórz plan<ArrowUpRight size={16} aria-hidden="true" /></Link></Button></div>
    </>}
  </div>
}
