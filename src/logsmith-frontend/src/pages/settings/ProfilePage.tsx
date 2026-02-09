import { useState, useEffect } from 'react'
import { useForm, FormProvider } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Loader2, LogOut } from 'lucide-react'
import { toast } from 'sonner'
import { useAuth } from '@/hooks/useAuth'
import { useAppDispatch } from '@/store'
import { fetchCurrentUser } from '@/store/slices/userSlice'
import { userService } from '@/lib/api/services/user.service'
import { updateUserSchema, type UpdateUserFormData } from '@/lib/validations/user'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { PageHeader } from '@/components/layout/PageHeader'
import type { Tenant } from '@/types'

export function ProfilePage() {
  const dispatch = useAppDispatch()
  const { user, logOut } = useAuth()
  const [userTenants, setUserTenants] = useState<Tenant[]>([])
  const [tenantsLoading, setTenantsLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  const form = useForm<UpdateUserFormData>({
    resolver: zodResolver(updateUserSchema),
    defaultValues: {
      firstName: user?.firstName ?? '',
      lastName: user?.lastName ?? '',
    },
  })

  useEffect(() => {
    if (user) {
      form.reset({
        firstName: user.firstName,
        lastName: user.lastName,
      })
    }
  }, [user, form])

  useEffect(() => {
    let cancelled = false

    async function loadTenants() {
      if (!user) return

      try {
        const data = await userService.getUserTenants(user.id)
        if (!cancelled) {
          setUserTenants(data)
        }
      } catch {
        //
      } finally {
        if (!cancelled) {
          setTenantsLoading(false)
        }
      }
    }

    loadTenants()
    return () => {
      cancelled = true
    }
  }, [user])

  const handleSave = async (data: UpdateUserFormData) => {
    if (!user) return

    const hasChanged =
      data.firstName !== user.firstName || data.lastName !== user.lastName
    if (!hasChanged) {
      toast.info('No changes to save.')
      return
    }

    setSaving(true)
    try {
      await userService.updateUser(user.id, data)
      dispatch(fetchCurrentUser())
      toast.success('Profile updated successfully')
    } catch {
      toast.error('Failed to update profile')
    } finally {
      setSaving(false)
    }
  }

  if (!user) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-48" />
        <Skeleton className="h-64 w-full" />
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Profile"
        description="Manage your account information"
      />

      {/* User Info */}
      <Card>
        <CardHeader>
          <CardTitle>Account Information</CardTitle>
          <CardDescription>Your account details</CardDescription>
        </CardHeader>
        <CardContent>
          <div className="flex items-start gap-6">
            <div className="flex h-16 w-16 shrink-0 items-center justify-center rounded-full bg-muted text-2xl font-semibold text-muted-foreground" aria-hidden="true">
              {user.firstName?.charAt(0).toUpperCase() ?? user.email.charAt(0).toUpperCase()}
            </div>
            <div className="space-y-3">
              <div>
                <span className="text-sm text-muted-foreground">Email</span>
                <p className="font-medium">{user.email}</p>
              </div>
              <div>
                <span className="text-sm text-muted-foreground">Display Name</span>
                <p className="font-medium">{user.displayName}</p>
              </div>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Edit Profile Form */}
      <Card>
        <CardHeader>
          <CardTitle>Edit Profile</CardTitle>
          <CardDescription>Update your personal information</CardDescription>
        </CardHeader>
        <CardContent>
          <FormProvider {...form}>
            <form onSubmit={form.handleSubmit(handleSave)} className="space-y-4">
              <FormField
                name="firstName"
                label="First Name"
                placeholder="Enter your first name"
              />

              <FormField
                name="lastName"
                label="Last Name"
                placeholder="Enter your last name"
              />

              <div className="flex justify-end">
                <Button type="submit" disabled={saving}>
                  {saving && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
                  Save Changes
                </Button>
              </div>
            </form>
          </FormProvider>
        </CardContent>
      </Card>

      {/* My Organizations */}
      <Card>
        <CardHeader>
          <CardTitle>My Organizations</CardTitle>
          <CardDescription>Organizations you belong to</CardDescription>
        </CardHeader>
        <CardContent>
          {tenantsLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-10 w-full" />
              <Skeleton className="h-10 w-full" />
            </div>
          ) : userTenants.length === 0 ? (
            <p className="text-sm text-muted-foreground">No organizations found</p>
          ) : (
            <ul className="space-y-2" role="list">
              {userTenants.map((tenant) => (
                <li key={tenant.id} className="flex items-center justify-between rounded-md border px-3 py-2">
                  <div>
                    <p className="font-medium text-sm">{tenant.name}</p>
                    <p className="text-xs text-muted-foreground">{tenant.alias}</p>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </CardContent>
      </Card>

      {/* Sign Out */}
      <Card>
        <CardHeader>
          <CardTitle>Session</CardTitle>
          <CardDescription>Sign out of your account</CardDescription>
        </CardHeader>
        <CardContent>
          <Button variant="destructive" onClick={logOut} className="gap-2">
            <LogOut className="h-4 w-4" />
            Sign Out
          </Button>
        </CardContent>
      </Card>
    </div>
  )
}
