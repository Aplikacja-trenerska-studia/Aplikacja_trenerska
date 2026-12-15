import { useEffect, useRef } from 'react'
import type { Blocker } from 'react-router-dom'
import { FilePenLine } from 'lucide-react'
import { Button } from './button'

export function UnsavedChangesDialog({ blocker }: { blocker: Blocker }) {
  const ref = useRef<HTMLDialogElement>(null)
  useEffect(() => {
    if (blocker.state === 'blocked' && !ref.current?.open) ref.current?.showModal()
    if (blocker.state !== 'blocked' && ref.current?.open) ref.current.close()
  }, [blocker.state])
  return <dialog ref={ref} aria-labelledby="unsaved-title" aria-describedby="unsaved-description" className="m-auto w-[calc(100%-2rem)] max-w-md rounded-3xl border bg-card p-6 shadow-2xl" onCancel={(event) => { event.preventDefault(); if (blocker.state === 'blocked') blocker.reset() }}>
    <span className="mb-5 flex size-12 items-center justify-center rounded-2xl bg-accent text-primary"><FilePenLine size={23} aria-hidden="true" /></span>
    <h2 id="unsaved-title" className="text-xl font-semibold tracking-tight">Masz niezapisane zmiany</h2>
    <p id="unsaved-description" className="mt-3 text-sm leading-6 text-muted-foreground">Możesz wrócić do formularza i je zapisać albo opuścić stronę i odrzucić wpisane dane.</p>
    <div className="mt-6 flex flex-wrap gap-2"><Button type="button" autoFocus onClick={() => { if (blocker.state === 'blocked') blocker.reset() }}>Wróć do formularza</Button><Button type="button" variant="outline" onClick={() => { if (blocker.state === 'blocked') blocker.proceed() }}>Odrzuć i przejdź dalej</Button></div>
  </dialog>
}
