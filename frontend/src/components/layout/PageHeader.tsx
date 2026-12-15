import type { ReactNode } from 'react'

export function PageHeader({ eyebrow, title, description, action, children, className = '' }: {
  eyebrow?: string; title: string; description?: string; action?: ReactNode; children?: ReactNode; className?: string
}) {
  return <header className={`space-y-3 ${className}`}>
    <div className="flex flex-wrap items-end justify-between gap-5">
      <div className="min-w-0 max-w-2xl space-y-2">
        {eyebrow && <p className="eyebrow">{eyebrow}</p>}
        <h1 className="page-heading">{title}</h1>
        {description && <p className="max-w-xl text-sm leading-7 text-muted-foreground">{description}</p>}
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </div>
    {children}
  </header>
}
