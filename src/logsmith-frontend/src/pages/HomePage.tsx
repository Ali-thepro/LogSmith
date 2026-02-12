import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ScrollText, Zap, Shield, Users, Menu } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { Button } from '@/components/ui/button'
import { ThemeToggle } from '@/components/ui/theme-toggle'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import {
  Sheet,
  SheetContent,
  SheetTrigger,
} from '@/components/ui/sheet'

const features = [
  {
    icon: Zap,
    title: 'Real-Time Ingestion',
    description:
      'Stream logs in real-time with sub-second latency powered by Kafka and resilient circuit breakers.',
  },
  {
    icon: Users,
    title: 'Multi-Tenant',
    description:
      'Isolate data per organization with built-in tenant management, team invitations, and role-based access.',
  },
  {
    icon: Shield,
    title: 'Secure by Default',
    description:
      'OAuth2/OIDC authentication via Keycloak with PKCE flows, webhook validation, and encrypted transport.',
  },
] as const

function PublicHeader() {
  const { isAuthenticated, logIn } = useAuth()
  const [open, setOpen] = useState(false)

  return (
    <header className="sticky top-0 z-50 w-full border-b bg-background/95 backdrop-blur supports-backdrop-filter:bg-background/60">
      <div className="container mx-auto flex h-16 items-center justify-between px-4">
        <Link to="/" className="flex items-center gap-2">
          <div className="flex h-8 w-8 items-center justify-center rounded-md bg-primary">
            <ScrollText className="h-4 w-4 text-primary-foreground" />
          </div>
          <span className="text-xl font-bold">LogSmith</span>
        </Link>

        <nav className="hidden items-center gap-2 md:flex">
          {isAuthenticated ? (
            <Button asChild variant="default">
              <Link to="/dashboard">Go to Dashboard</Link>
            </Button>
          ) : (
            <>
              <Button variant="ghost" onClick={() => logIn()}>
                Log In
              </Button>
              <Button asChild>
                <Link to="/register">Sign Up</Link>
              </Button>
            </>
          )}
          <ThemeToggle />
        </nav>

        <div className="flex items-center gap-2 md:hidden">
          <ThemeToggle />
          <Sheet open={open} onOpenChange={setOpen}>
            <SheetTrigger asChild>
              <Button variant="ghost" size="icon">
                <Menu className="h-5 w-5" />
                <span className="sr-only">Toggle menu</span>
              </Button>
            </SheetTrigger>
            <SheetContent side="left" className="w-60 sm:w-75">
              <nav className="flex flex-col space-y-4 mt-12 px-2">
                {isAuthenticated ? (
                  <Button asChild variant="default" onClick={() => setOpen(false)}>
                    <Link to="/dashboard">Go to Dashboard</Link>
                  </Button>
                ) : (
                  <>
                    <Button
                      variant="ghost"
                      className="justify-start"
                      onClick={() => {
                        setOpen(false)
                        logIn()
                      }}
                    >
                      Log In
                    </Button>
                    <Button asChild className="justify-start" onClick={() => setOpen(false)}>
                      <Link to="/register">Sign Up</Link>
                    </Button>
                  </>
                )}
              </nav>
            </SheetContent>
          </Sheet>
        </div>
      </div>
    </header>
  )
}

function HeroSection() {
  const { logIn, isAuthenticated } = useAuth()

  return (
    <section className="container mx-auto flex flex-col items-center gap-8 px-4 py-24 text-center md:py-32">
      <h1 className="max-w-3xl text-4xl font-bold tracking-tight sm:text-5xl md:text-6xl">
        Log ingestion, simplified
      </h1>
      <p className="max-w-2xl text-lg text-muted-foreground md:text-xl">
        LogSmith is a multi-tenant log ingestion and processing platform. Collect, route, and
        analyze your logs in real-time with enterprise-grade reliability.
      </p>
      <div className="flex flex-col gap-3 sm:flex-row">
        <Button size="lg" asChild>
          <Link to="/register">Get Started</Link>
        </Button>
        {!isAuthenticated ? (
          <Button size="lg" variant="outline" onClick={() => logIn()}>
            Log In
          </Button>
        ): (
          <>
            <Button size="lg" variant="outline" asChild>
              <Link to="/dashboard">Go to Dashboard</Link>
            </Button>
          </>
        )}
      </div>
    </section>
  )
}

function FeaturesSection() {
  return (
    <section className="container mx-auto px-4 py-16">
      <div className="grid gap-6 md:grid-cols-3">
        {features.map((feature) => (
          <Card key={feature.title}>
            <CardHeader>
              <feature.icon className="mb-2 h-8 w-8 text-primary" />
              <CardTitle className="text-lg">{feature.title}</CardTitle>
            </CardHeader>
            <CardContent>
              <p className="text-sm text-muted-foreground">{feature.description}</p>
            </CardContent>
          </Card>
        ))}
      </div>
    </section>
  )
}

function Footer() {
  return (
    <footer className="border-t py-8">
      <div className="container mx-auto px-4 text-center text-sm text-muted-foreground">
        &copy; {new Date().getFullYear()} LogSmith. All rights reserved.
      </div>
    </footer>
  )
}

export function HomePage() {
  return (
    <div className="min-h-screen bg-background">
      <PublicHeader />
      <HeroSection />
      <FeaturesSection />
      <Footer />
    </div>
  )
}
