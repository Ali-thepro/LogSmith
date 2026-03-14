import type { ReactNode } from 'react'
import { AppSidebar } from './Sidebar'
import { Header } from './Header'
import {
  SidebarProvider,
  SidebarInset,
} from '@/components/ui/sidebar'
import { CommandPalette } from '@/components/command-palette/CommandPalette'
import { CommandPaletteProvider } from '@/components/command-palette/CommandPaletteContext'

interface MainLayoutProps {
  children: ReactNode
}

export function MainLayout({ children }: MainLayoutProps) {
  return (
    <SidebarProvider>
      <CommandPaletteProvider>
        <AppSidebar />
        <SidebarInset className="min-w-0 overflow-hidden">
          <Header />
          <main className="flex-1 overflow-hidden p-6">{children}</main>
        </SidebarInset>
        <CommandPalette />
      </CommandPaletteProvider>
    </SidebarProvider>
  )
}
