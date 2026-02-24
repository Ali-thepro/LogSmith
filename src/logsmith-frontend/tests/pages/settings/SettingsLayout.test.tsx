import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { SettingsLayout } from '@/pages/settings/SettingsLayout'

describe('SettingsLayout', () => {
  it('renders outlet content', () => {
    render(
      <MemoryRouter initialEntries={['/settings/general']}>
        <Routes>
          <Route path="/settings" element={<SettingsLayout />}>
            <Route path="general" element={<div>General Content</div>} />
          </Route>
        </Routes>
      </MemoryRouter>
    )

    expect(screen.getByText('General Content')).toBeInTheDocument()
  })

  it('renders as a max-width container', () => {
    const { container } = render(
      <MemoryRouter initialEntries={['/settings/general']}>
        <Routes>
          <Route path="/settings" element={<SettingsLayout />}>
            <Route path="general" element={<div>Content</div>} />
          </Route>
        </Routes>
      </MemoryRouter>
    )

    const wrapper = container.firstChild as HTMLElement
    expect(wrapper).toHaveClass('max-w-4xl')
  })
})
