import { Sun, Moon, Monitor, Check } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useTheme, type Theme } from '@/hooks/useTheme'

interface ThemeOption {
  value: Theme
  label: string
  icon: React.ReactNode
}

const themeOptions: ThemeOption[] = [
  {
    value: 'light',
    label: 'Light',
    icon: <Sun className="mr-2 h-4 w-4" data-testid="sun-icon" />,
  },
  {
    value: 'dark',
    label: 'Dark',
    icon: <Moon className="mr-2 h-4 w-4" data-testid="moon-icon" />,
  },
  {
    value: 'system',
    label: 'System',
    icon: <Monitor className="mr-2 h-4 w-4" data-testid="monitor-icon" />,
  },
]

export function ThemeToggle() {
  const { theme, setTheme } = useTheme()

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" size="icon" aria-label="Toggle theme">
          <Sun
            className="h-5 w-5 rotate-0 scale-100 transition-all dark:-rotate-90 dark:scale-0"
            data-testid="sun-icon"
          />
          <Moon
            className="absolute h-5 w-5 rotate-90 scale-0 transition-all dark:rotate-0 dark:scale-100"
            data-testid="moon-icon"
          />
          <span className="sr-only">Toggle theme</span>
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        {themeOptions.map((option) => (
          <DropdownMenuItem
            key={option.value}
            onClick={() => setTheme(option.value)}
          >
            {option.icon}
            <span>{option.label}</span>
            {theme === option.value && (
              <Check className="ml-auto h-4 w-4" data-testid="check-icon" />
            )}
          </DropdownMenuItem>
        ))}
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
