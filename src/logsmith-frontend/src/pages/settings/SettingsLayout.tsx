import { Outlet } from 'react-router-dom'

export function SettingsLayout() {
  return (
    <div className="max-w-4xl">
      <Outlet />
    </div>
  )
}
