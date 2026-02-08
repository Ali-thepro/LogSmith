import { useTheme } from '@/hooks/useTheme'
import { useGlobalShortcut } from '@/hooks/useGlobalShortcut'

export function ThemeShortcuts() {
  const { isDark, setTheme } = useTheme()

  useGlobalShortcut(
    't',
    () => {
      setTheme(isDark ? 'light' : 'dark')
    },
    { meta: true, alt: true }
  )

  return null
}
