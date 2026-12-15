import { Link } from 'react-router-dom'
import { RefreshCw } from 'lucide-react'
import { Button } from '@/components/ui/button'

export function RouteError() {
  return <main className="mx-auto flex min-h-svh max-w-lg flex-col justify-center gap-5 p-6"><p className="eyebrow">Aplikacja trenerska</p><h1 className="page-heading">Wróćmy do treningu.</h1><p className="text-sm leading-7 text-muted-foreground">Nie udało się otworzyć tej strony. Odśwież aplikację, aby pobrać jej aktualną wersję.</p><div className="flex flex-wrap gap-3"><Button onClick={() => window.location.reload()}><RefreshCw size={16} aria-hidden="true" />Odśwież aplikację</Button><Button asChild variant="outline"><Link to="/" reloadDocument>Strona główna</Link></Button></div></main>
}
