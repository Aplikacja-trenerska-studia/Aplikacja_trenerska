import { Link } from 'react-router-dom'
import { ArrowRight, ArrowUpRight, Calculator, CalendarPlus, ChartColumn, Dumbbell, ListChecks, Play } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { PageHeader } from '@/components/layout/PageHeader'
import { ResourceStatus } from '@/components/ui/resource-status'
import { ScheduleEntryCard } from '@/components/calendar/ScheduleEntryCard'
import { useApiResource } from '@/hooks/use-api-resource'
import { useAuthSession } from '@/hooks/use-auth-session'
import { formatMoment, numberFormat } from '@/lib/progress'
import { formatDay, isoDate } from '@/lib/schedule'
import { formatTonnage, formatVolume, summaryPath, volumeChange, volumeExplanation } from '@/lib/stats'
import type { Agenda } from '@/types/schedule'
import type { SessionSummary, StatsSummary } from '@/types/stats'

export function HomePage() {
  const { loggedIn, user, token } = useAuthSession()
  if (loggedIn) return <Dashboard key={token} name={user?.displayName || 'sportowcu'} />
  return <div className="space-y-16 pb-5 sm:space-y-24 sm:pt-4">
    <section className="grid items-center gap-9 lg:grid-cols-[.94fr_1.06fr] lg:gap-16">
      <div className="py-4 sm:py-8">
        <h1 className="max-w-lg text-[clamp(2.6rem,4.7vw,4.3rem)] font-semibold leading-[1.09] tracking-[-.045em]">Zaplanuj trening.<br />Zapisz wyniki.</h1>
        <p className="mt-6 max-w-md text-base leading-8 text-muted-foreground">Ułóż własny plan, sprawdź sposób wykonania ćwiczeń i prowadź dziennik treningów.</p>
        <div className="mt-8 flex flex-wrap items-center gap-3"><Button asChild size="lg"><Link to="/rejestracja">Utwórz konto<ArrowRight size={17} aria-hidden="true" /></Link></Button><Button asChild variant="ghost" size="lg"><Link to="/logowanie">Mam już konto</Link></Button></div>
      </div>
      <img src="/images/editorial/training-studio.webp" alt="Przygotowanie do treningu w sali ćwiczeń" width="1440" height="1200" fetchPriority="high" className="aspect-[6/5] w-full rounded-sm bg-muted object-cover lg:min-h-112" />
    </section>
    <section className="grid items-center gap-8 border-t pt-10 sm:pt-14 md:grid-cols-[.8fr_1fr] md:gap-16" aria-labelledby="home-tools-heading">
      <img src="/images/editorial/equipment-detail.webp" alt="Sprzęt treningowy w sali ćwiczeń" width="1200" height="900" loading="lazy" className="aspect-[4/3] w-full rounded-sm bg-muted object-cover" />
      <div>
        <h2 id="home-tools-heading" className="text-2xl font-semibold leading-snug tracking-tight sm:text-3xl">Plan, ćwiczenia i historia<br className="hidden sm:block" /> w jednym miejscu.</h2>
        <dl className="mt-7 divide-y border-t">{[
          { title: 'Własny plan', description: 'Rozpisz dni, ćwiczenia, serie i obciążenia. Dopasuj je do swojego tygodnia.' },
          { title: 'Baza ćwiczeń', description: 'Sprawdź pozycję, potrzebny sprzęt i wskazówki do wykonania ruchu.' },
          { title: 'Dziennik treningów', description: 'Zapisuj wykonane serie. Wracaj do wyników, pomiarów i osobistych rekordów.' },
        ].map(({ title, description }) => <div key={title} className="py-5"><dt className="text-sm font-semibold">{title}</dt><dd className="mt-1.5 max-w-lg text-sm leading-7 text-muted-foreground">{description}</dd></div>)}</dl>
      </div>
    </section>
  </div>
}

function Dashboard({ name }: { name: string }) {
  const today = isoDate()
  const agenda = useApiResource<Agenda>(`/api/schedule/agenda?date=${today}`)
  const stats = useApiResource<StatsSummary>(summaryPath(4))
  const sessions = useApiResource<SessionSummary[]>('/api/stats/sessions?limit=3')
  return <div className="w-full space-y-9">
    <PageHeader eyebrow={formatDay(today, { weekday: 'long', day: 'numeric', month: 'long' })} title={`Witaj, ${name}!`} description="Plan dnia i ostatnie zapisane wyniki." />
    <div className="grid items-start gap-8 lg:grid-cols-[1.45fr_1fr] xl:gap-12">
      <TodayCard agenda={agenda} />
      <section aria-labelledby="start-workout-heading" className="overflow-hidden rounded-lg border bg-card">
        <img src="/images/editorial/training-studio.webp" alt="Przygotowanie do treningu w sali ćwiczeń" width="1440" height="800" className="h-44 w-full bg-muted object-cover object-[center_55%] xl:h-48" />
        <div className="p-5"><h2 id="start-workout-heading" className="text-lg font-semibold tracking-tight">Zapisz dzisiejszy trening</h2><p className="mt-2 text-sm leading-6 text-muted-foreground">Otwórz plan i zanotuj wykonane serie.</p><Button asChild className="mt-5"><Link to="/trening"><Play size={15} aria-hidden="true" />Rozpocznij trening</Link></Button></div>
      </section>
    </div>
    <WeekCard stats={stats} />
    <section aria-labelledby="recent-workouts-heading" className="border-t pt-5">
      <div className="mb-4 flex items-center justify-between gap-3"><h2 id="recent-workouts-heading" className="text-lg font-semibold tracking-tight">Ostatnie treningi</h2><Link to="/progres" className="inline-flex min-h-11 items-center gap-1 text-xs font-semibold text-primary">Historia<ArrowUpRight size={14} aria-hidden="true" /></Link></div>
      <ResourceStatus loading={sessions.loading} error={sessions.error} onRetry={sessions.reload} label="Wczytywanie ostatnich treningów…" />
      {!sessions.loading && !sessions.error && sessions.data && (sessions.data.length ? <ul className="divide-y">{sessions.data.map((session) => <li key={session.sessionId} className="grid items-center gap-2 py-4 first:pt-0 sm:grid-cols-[1fr_auto] sm:gap-6">
        <div className="min-w-0"><p className="break-words text-sm font-semibold">{session.dayName}<span className="mx-2 font-normal text-muted-foreground">/</span><span className="font-normal text-muted-foreground">{session.planName}</span></p><p className="mt-1 text-xs leading-5 text-muted-foreground">{formatMoment(session.time)}</p></div>
        <p className="text-xs tabular-nums text-muted-foreground">{session.exercises} ćw. <span className="mx-1.5">·</span>{session.sets} serii <span className="mx-1.5">·</span><span className="font-semibold text-foreground">{formatVolume(session.volume)}</span></p>
      </li>)}</ul> : <div className="py-2 text-sm text-muted-foreground"><p>Tu pojawią się Twoje wykonane treningi.</p><Link to="/trening" className="mt-2 inline-flex min-h-11 items-center gap-2 font-semibold text-primary">Zapisz pierwszy trening<ArrowRight size={15} aria-hidden="true" /></Link></div>)}
    </section>
    <nav aria-label="Szybkie akcje" className="flex flex-wrap gap-x-7 gap-y-1 border-t pt-4">{[
      { to: '/cwiczenia', label: 'Baza ćwiczeń', Icon: Dumbbell },
      { to: '/plany', label: 'Moje plany', Icon: ListChecks },
      { to: '/statystyki', label: 'Statystyki', Icon: ChartColumn },
      { to: '/kalkulatory', label: 'Kalkulatory', Icon: Calculator },
    ].map(({ to, label, Icon }) => <Link key={to} to={to} className="inline-flex min-h-11 items-center gap-2 text-sm text-muted-foreground hover:text-foreground"><Icon size={16} aria-hidden="true" />{label}<ArrowUpRight size={13} aria-hidden="true" /></Link>)}</nav>
  </div>
}

function TodayCard({ agenda }: { agenda: ReturnType<typeof useApiResource<Agenda>> }) {
  const data = agenda.data
  const next = data?.upcoming[0]
  return <section aria-labelledby="today-heading" className="border-t pt-5">
    <div className="mb-5 flex items-center justify-between gap-2"><h2 id="today-heading" className="text-lg font-semibold tracking-tight">Dziś do zrobienia</h2><Link to="/kalendarz" className="inline-flex min-h-11 items-center gap-1 text-xs font-semibold text-primary">Kalendarz<ArrowUpRight size={14} aria-hidden="true" /></Link></div>
    <div className="space-y-5">
      <ResourceStatus loading={agenda.loading} error={agenda.error} onRetry={agenda.reload} label="Wczytywanie planu dnia…" />
      {!agenda.loading && !agenda.error && data && <>
        {data.today.length ? <div className="space-y-3">{data.today.map((entry) => <ScheduleEntryCard key={entry.id} entry={entry} onChanged={agenda.reload} />)}</div>
          : <div className="pb-4 text-sm text-muted-foreground"><p>Na dziś nie masz zaplanowanego treningu.</p><Button asChild size="sm" variant="outline" className="mt-4"><Link to={`/kalendarz?dzien=${data.date}`}><CalendarPlus size={15} aria-hidden="true" />Zaplanuj trening</Link></Button></div>}
        {next && <section className="space-y-3 border-t pt-5" aria-labelledby="next-heading"><h3 id="next-heading" className="text-sm font-medium text-muted-foreground">Najbliższy trening{data.upcoming.length > 1 && <span className="ml-1 font-normal"> · jeszcze {data.upcoming.length - 1} w ciągu 7 dni</span>}</h3><ScheduleEntryCard entry={next} showDate onChanged={agenda.reload} /></section>}
        {data.overdue.length > 0 && <details className="rounded-lg border border-[#dfd6c3] bg-[#f7f4ed] p-4"><summary className="min-h-7 cursor-pointer text-sm font-semibold text-[#715725]">Zaległe z ostatnich dni ({data.overdue.length})</summary><div className="mt-4 space-y-3">{data.overdue.map((entry) => <ScheduleEntryCard key={entry.id} entry={entry} showDate onChanged={agenda.reload} />)}</div></details>}
      </>}
    </div>
  </section>
}

function WeekCard({ stats }: { stats: ReturnType<typeof useApiResource<StatsSummary>> }) {
  const data = stats.data
  const current = data?.weeks[data.weeks.length - 1]
  const change = data ? volumeChange(data.weeks) : null
  return <section aria-labelledby="week-heading" className="space-y-4 border-t pt-5">
    <div className="flex items-center justify-between gap-2"><h2 id="week-heading" className="text-lg font-semibold tracking-tight">Ten tydzień</h2><Link to="/statystyki" className="inline-flex min-h-11 items-center gap-1 text-xs font-semibold text-primary">Więcej statystyk<ArrowUpRight size={14} aria-hidden="true" /></Link></div>
    <ResourceStatus loading={stats.loading} error={stats.error} onRetry={stats.reload} label="Wczytywanie podsumowania…" />
    {!stats.loading && !stats.error && current && <>
      <dl className="grid gap-6 py-2 sm:grid-cols-3 sm:gap-0 sm:divide-x">{[
        { label: 'Wykonane treningi', value: numberFormat.format(current.sessions), note: 'Zapisane sesje treningowe' },
        { label: 'Wykonane serie', value: numberFormat.format(current.sets), note: 'Serie ze wszystkich ćwiczeń' },
        { label: 'Łączna objętość', value: formatTonnage(current.volume), note: change === null ? 'Suma ciężaru × powtórzenia' : `${change >= 0 ? '+' : ''}${change}% względem poprzedniego tygodnia` },
      ].map(({ label, value, note }) => <div key={label} className="sm:px-6 sm:first:pl-0 sm:last:pr-0"><dt className="text-xs text-muted-foreground">{label}</dt><dd className="metric-value mt-3 break-words">{value}</dd><dd className="mt-2 text-xs leading-5 text-muted-foreground">{note}</dd></div>)}</dl>
      <details className="text-xs text-muted-foreground"><summary className="inline-flex min-h-9 cursor-pointer items-center gap-1 text-primary">Jak rozumieć objętość?</summary><p className="max-w-3xl pb-2 leading-6">{volumeExplanation} Bieżący tydzień do dziś porównujemy z całym poprzednim tygodniem.</p></details>
    </>}
  </section>
}
