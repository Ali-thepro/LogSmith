import { useEffect } from 'react'
import { useNavigate, useLocation, Link } from 'react-router-dom'
import { useForm, FormProvider } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod/v4'
import { ScrollText } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { ThemeToggle } from '@/components/ui/theme-toggle'
import { toast } from 'sonner'

const loginSchema = z.object({
  email: z.email('Please enter a valid email address'),
})

type LoginFormData = z.infer<typeof loginSchema>

export function LoginPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const { isAuthenticated, loginInProgress, logIn } = useAuth()

  const methods = useForm<LoginFormData>({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      email: '',
    },
  })

  useEffect(() => {
    if (isAuthenticated) {
      navigate('/', { replace: true })
    }
  }, [isAuthenticated, navigate])

  useEffect(() => {
    const state = location.state as { authError?: string } | null
    if (state?.authError) {
      toast.error(state.authError)
      // Clear the state so it doesn't show again on refresh
      navigate(location.pathname, { replace: true, state: {} })
    }
  }, [location.state, location.pathname, navigate])

  const onSubmit = (data: LoginFormData) => {
    logIn(undefined, { login_hint: data.email })
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-background p-4">
      <div className="absolute top-4 right-4">
        <ThemeToggle />
      </div>

      <Card className="w-full max-w-md">
        <CardHeader className="text-center space-y-4">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-lg bg-primary">
            <ScrollText className="h-6 w-6 text-primary-foreground" />
          </div>
          <div className="space-y-1.5">
            <CardTitle className="text-3xl font-bold">LogSmith</CardTitle>
            <CardDescription>
              Sign in to your account
            </CardDescription>
          </div>
        </CardHeader>
        <CardContent>
          <FormProvider {...methods}>
            <form onSubmit={methods.handleSubmit(onSubmit)} className="space-y-4" noValidate>
              <FormField
                name="email"
                label="Email"
                type="email"
                placeholder="name@example.com"
              />

              <Button
                type="submit"
                className="w-full"
                size="lg"
                disabled={loginInProgress}
              >
                {loginInProgress ? 'Signing in...' : 'Sign in'}
              </Button>
            </form>
          </FormProvider>

          <p className="mt-6 text-center text-sm text-muted-foreground">
            Don&apos;t have an account?{' '}
            <Link to="/register" className="text-primary underline-offset-4 hover:underline">
              Create one
            </Link>
          </p>
        </CardContent>
      </Card>
    </div>
  )
}
