import type { ReactNode } from 'react'
import { Card, CardContent, CardDescription, CardHeader } from '@/components/ui/card'

export function AuthCard({ icon, title, description, children }: { icon: ReactNode; title: string; description: string; children: ReactNode }) {
  return <Card>
    <CardHeader className="space-y-3 pb-5 pt-8">
      <div className="mb-1 text-primary [&>svg]:size-6" aria-hidden="true">{icon}</div>
      <h1 className="page-heading text-[2rem]">{title}</h1>
      <CardDescription className="leading-relaxed">{description}</CardDescription>
    </CardHeader>
    <CardContent>{children}</CardContent>
  </Card>
}
