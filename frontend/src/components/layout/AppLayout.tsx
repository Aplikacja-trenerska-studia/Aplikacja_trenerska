import { Suspense, useState } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { Calculator, CalendarDays, ChartColumn, ChartNoAxesCombined, ClipboardList, Dumbbell, House, LogOut, Menu, Play, ShieldCheck, UserRound, UsersRound, X } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { useAuthSession } from '@/hooks/use-auth-session'
import { clearSession } from '@/lib/auth-storage'

const navigation = [
  { to: '/', label: 'Pulpit', Icon: House, group: 'Trening' },
  { to: '/plany', label: 'Moje plany', Icon: ClipboardList, group: 'Trening' },
  { to: '/cwiczenia', label: 'Ćwiczenia', Icon: Dumbbell, group: 'Trening' },
  { to: '/trening', label: 'Zapisz trening', Icon: Play, group: 'Trening' },
  { to: '/kalendarz', label: 'Kalendarz', Icon: CalendarDays, group: 'Trening' },
  { to: '/progres', label: 'Progres', Icon: ChartNoAxesCombined, group: 'Postępy' },
  { to: '/statystyki', label: 'Statystyki', Icon: ChartColumn, group: 'Postępy' },
  { to: '/kalkulatory', label: 'Kalkulatory', Icon: Calculator, group: 'Postępy' },
  { to: '/wspolpraca', label: 'Współpraca', Icon: UsersRound, group: 'Współpraca' },
]

function Brand({ dark = false }: { dark?: boolean }) {
  return <Link to="/" className={`inline-flex items-center gap-3 ${dark ? 'text-white' : 'text-foreground'}`}>
    <Dumbbell size={25} strokeWidth={1.6} aria-hidden="true" className="shrink-0" />
    <span className="text-[.88rem] font-semibold leading-snug tracking-tight">Aplikacja<span className="block">trenerska</span></span>
  </Link>
}

function MobileMenu({ items }: { items: typeof navigation }) {
  const [open, setOpen] = useState(false)
  return <div className="lg:hidden">
    <Button variant="outline" className="size-11 p-0" aria-label={open ? 'Zamknij menu' : 'Otwórz menu'} aria-expanded={open} aria-controls="mobile-navigation" onClick={() => setOpen(!open)}>{open ? <X size={20} /> : <Menu size={20} />}</Button>
    {open && <nav id="mobile-navigation" aria-label="Menu aplikacji" className="absolute inset-x-4 top-[4.75rem] z-40 grid grid-cols-2 gap-1 rounded-lg border bg-card p-3 shadow-lg sm:inset-x-6">{items.map(({ to, label, Icon }) => <NavLink key={to} to={to} end={to === '/'} onClick={() => setOpen(false)} className={({ isActive }) => `flex min-h-12 items-center gap-2 rounded-md px-3 py-2 text-sm ${isActive ? 'bg-accent font-semibold text-primary' : 'text-muted-foreground hover:bg-muted'}`}><Icon size={18} aria-hidden="true" />{label}</NavLink>)}</nav>}
  </div>
}

export function AppLayout() {
  const navigate = useNavigate()
  const { loggedIn, user } = useAuthSession()
  const { pathname } = useLocation()
  const items = [...navigation,
    ...(user?.role === 'TRAINER' ? [{ to: '/trener', label: 'Panel trenera', Icon: UsersRound, group: 'Współpraca' }] : []),
    ...(user?.role === 'ADMIN' ? [{ to: '/admin', label: 'Administracja', Icon: ShieldCheck, group: 'Współpraca' }] : []),
  ]
  const accountPage = pathname !== '/' && !loggedIn || ['/confirm-email', '/confirm-deletion', '/reset-password', '/forgot-password', '/logowanie', '/rejestracja'].includes(pathname)
  const initials = (user?.displayName || 'Użytkownik').trim().split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toLocaleUpperCase('pl-PL')
  function logout() {
    if (!window.dispatchEvent(new Event('aplikacja:before-logout', { cancelable: true }))) return
    clearSession()
    navigate('/logowanie', { replace: true })
  }
  return <div className="min-h-svh">
    <a className="skip-link" href="#main-content">Przejdź do treści</a>
    {loggedIn && <aside className="app-sidebar fixed inset-y-0 left-0 z-30 hidden w-60 flex-col px-4 pb-6 pt-7 lg:flex">
      <div className="px-3"><Brand dark /></div>
      <nav aria-label="Menu główne" className="mt-10 min-h-0 flex-1 space-y-7 overflow-y-auto">{['Trening', 'Postępy', 'Współpraca'].map((group) => <div key={group}><p className="mb-2 px-3 text-xs text-[#8e9ba5]">{group}</p><div className="space-y-1">{items.filter((item) => item.group === group).map(({ to, label, Icon }) => <NavLink key={to} to={to} end={to === '/'} className="app-nav-link"><Icon size={17} strokeWidth={1.7} aria-hidden="true" />{label}</NavLink>)}</div></div>)}</nav>
      <Link to="/profil" className="mt-6 flex min-h-11 items-center gap-2 border-t border-white/12 px-3 pt-4 text-xs text-[#a7b3bd] hover:text-white"><UserRound size={15} aria-hidden="true" />Ustawienia konta</Link>
    </aside>}
    <div className={loggedIn ? 'lg:pl-60' : ''}>
      <header className="relative z-20 border-b bg-background">
        <div className="mx-auto flex min-h-19 max-w-7xl flex-wrap items-center justify-between gap-3 px-4 py-3 sm:px-7 lg:px-10">
          <div className={loggedIn ? 'lg:hidden' : ''}><Brand /></div>
          {loggedIn && <div className="hidden text-sm text-muted-foreground lg:block">{items.find((item) => item.to === pathname)?.label || 'Aplikacja trenerska'}</div>}
          {loggedIn ? <div className="flex items-center gap-1 sm:gap-3">
            <Link to="/profil" className="flex min-h-11 items-center gap-2 rounded-md px-2 text-sm hover:bg-muted"><span className="flex size-8 items-center justify-center rounded-md bg-secondary text-xs font-semibold text-primary" aria-hidden="true">{initials}</span><span className="hidden max-w-36 truncate sm:inline">{user?.displayName || 'Mój profil'}</span><span className="sr-only sm:hidden">Mój profil</span></Link>
            <Button variant="ghost" size="sm" className="hidden sm:inline-flex" onClick={logout}><LogOut size={15} aria-hidden="true" />Wyloguj</Button>
            <MobileMenu key={pathname} items={items} />
          </div> : <div className="flex items-center gap-1 sm:gap-2"><Button asChild variant="ghost" size="sm"><Link to="/logowanie">Logowanie</Link></Button><Button asChild size="sm" className="hidden sm:inline-flex"><Link to="/rejestracja">Utwórz konto</Link></Button></div>}
        </div>
      </header>
      <main id="main-content" tabIndex={-1} className={`mx-auto min-h-[calc(100svh-11rem)] w-full px-4 pt-7 outline-none sm:px-7 sm:pt-9 lg:px-10 lg:pb-10 ${loggedIn ? 'pb-28' : 'pb-12'} ${accountPage ? 'max-w-xl lg:pt-14' : 'max-w-7xl'}`}>
        <Suspense fallback={<div role="status" className="py-8 text-sm text-muted-foreground">Wczytywanie strony…</div>}><Outlet /></Suspense>
        {loggedIn && <div className="mt-8 border-t pt-4 sm:hidden"><Button variant="ghost" size="sm" onClick={logout}><LogOut size={16} aria-hidden="true" />Wyloguj</Button></div>}
      </main>
      <footer className={`mx-auto max-w-7xl px-4 text-xs text-muted-foreground sm:px-7 lg:px-10 lg:pb-6 ${loggedIn ? 'pb-28' : 'pb-8'}`}><div className="flex flex-wrap items-center justify-between gap-2 border-t pt-5"><p>Aplikacja trenerska</p>{loggedIn && <Link to="/profil" className="inline-flex min-h-11 items-center gap-1.5"><UserRound size={13} aria-hidden="true" />Ustawienia konta</Link>}</div></footer>
    </div>
    {loggedIn && <nav aria-label="Skróty mobilne" className="fixed inset-x-0 bottom-0 z-30 flex justify-around border-t bg-card pb-[max(.5rem,env(safe-area-inset-bottom))] pt-2 lg:hidden">{[
      { to: '/', label: 'Pulpit', Icon: House }, { to: '/plany', label: 'Plany', Icon: ClipboardList },
      { to: '/trening', label: 'Trening', Icon: Play }, { to: '/progres', label: 'Progres', Icon: ChartNoAxesCombined },
    ].map(({ to, label, Icon }) => <NavLink key={to} to={to} end={to === '/'} className={({ isActive }) => `flex min-h-12 min-w-16 flex-col items-center justify-center gap-1 px-3 text-[.64rem] ${isActive ? 'font-semibold text-primary' : 'text-muted-foreground'}`}><Icon size={20} aria-hidden="true" />{label}</NavLink>)}</nav>}
  </div>
}
