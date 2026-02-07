interface NavigatorUAData {
  platform: string
}

declare global {
  interface Navigator {
    userAgentData?: NavigatorUAData
  }
}

function detectPlatform(): string {
  if (typeof navigator === 'undefined') return ''
  if (navigator.userAgentData?.platform) {
    return navigator.userAgentData.platform
  }
  return navigator.userAgent ?? ''
}

const platform = detectPlatform()
export const isMac = /mac/i.test(platform)
export const isWindows = /win/i.test(platform)

export const modifierSymbols = {
  meta: isMac ? '⌘' : 'Ctrl',
  alt: isMac ? '⌥' : 'Alt',
  shift: '⇧',
  ctrl: 'Ctrl',
} as const

export interface ShortcutModifiers {
  meta?: boolean
  alt?: boolean
  shift?: boolean
  ctrl?: boolean
}

export function formatShortcut(
  key: string,
  modifiers: ShortcutModifiers = { meta: true }
): string {
  const modOrder: Array<keyof ShortcutModifiers> = ['meta', 'ctrl', 'alt', 'shift']
  const activeModifiers = modOrder.filter((mod) => modifiers[mod])
  const symbols = activeModifiers.map((mod) => modifierSymbols[mod])

  if (isMac && activeModifiers.length === 1 && activeModifiers[0] === 'meta') {
    return `${symbols[0]}${key.toUpperCase()}`
  }

  return [...symbols, key.toUpperCase()].join('+')
}

export function getKbdClasses(additionalClasses?: string): string {
  const base = 'pointer-events-none inline-flex h-5 select-none items-center gap-1 rounded border bg-muted px-1.5 font-mono text-[10px] font-medium text-muted-foreground'
  return additionalClasses ? `${base} ${additionalClasses}` : base
}
