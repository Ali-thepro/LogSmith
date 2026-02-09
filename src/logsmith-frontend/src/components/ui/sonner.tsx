import { Toaster as SonnerToaster } from 'sonner'
import { useTheme } from '@/hooks/useTheme'

export function Toaster() {
  const { isDark } = useTheme()

  return (
    <SonnerToaster
      theme={isDark ? 'dark' : 'light'}
      position="top-right"
      closeButton
    />
  )
}
