import { useEffect, useRef } from 'react'
import { useBlocker } from 'react-router-dom'

export function useUnsavedChanges(dirty: boolean) {
  const allowed = useRef(false)
  const blocker = useBlocker(({ currentLocation, nextLocation }) => dirty && !allowed.current &&
    `${currentLocation.pathname}${currentLocation.search}${currentLocation.hash}` !== `${nextLocation.pathname}${nextLocation.search}${nextLocation.hash}`)
  useEffect(() => {
    function warn(event: BeforeUnloadEvent) {
      if (dirty && !allowed.current) { event.preventDefault(); event.returnValue = '' }
    }
    window.addEventListener('beforeunload', warn)
    function beforeLogout(event: Event) {
      if (!dirty || allowed.current) return
      if (window.confirm('Wylogowanie odrzuci niezapisane zmiany. Czy chcesz się wylogować?')) allowed.current = true
      else event.preventDefault()
    }
    window.addEventListener('aplikacja:before-logout', beforeLogout)
    return () => {
      window.removeEventListener('beforeunload', warn)
      window.removeEventListener('aplikacja:before-logout', beforeLogout)
    }
  }, [dirty])
  return { blocker, allowLeave: () => { allowed.current = true } }
}
