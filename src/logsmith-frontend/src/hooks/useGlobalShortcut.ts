import { useEffect, useLayoutEffect, useRef } from 'react'

type ShortcutCallback = (e: KeyboardEvent) => void

export interface ShortcutModifiers {
  meta?: boolean
  alt?: boolean
  shift?: boolean
  ctrl?: boolean
}

export function useGlobalShortcut(
  key: string,
  callback: ShortcutCallback,
  modifiers: ShortcutModifiers | boolean = true
) {
  const callbackRef = useRef(callback)

  useLayoutEffect(() => {
    callbackRef.current = callback
  })

  const normalizedModifiers: ShortcutModifiers =
    typeof modifiers === 'boolean' ? { meta: modifiers } : modifiers

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key.toLowerCase() !== key.toLowerCase()) return

      const requiredMeta = normalizedModifiers.meta ?? false
      const requiredAlt = normalizedModifiers.alt ?? false
      const requiredShift = normalizedModifiers.shift ?? false
      const requiredCtrl = normalizedModifiers.ctrl ?? false

      const actualMeta = e.metaKey || (requiredMeta && e.ctrlKey) // meta can be Cmd or Ctrl
      const actualAlt = e.altKey
      const actualShift = e.shiftKey
      const actualCtrl = e.ctrlKey

      if (requiredMeta && requiredCtrl) {
        if (!actualCtrl || !actualMeta) return
      } else if (requiredMeta) {
        if (!actualMeta) return
      } else if (requiredCtrl) {
        if (!actualCtrl) return
      } else {
        if (e.metaKey || e.ctrlKey) return
      }

      if (requiredAlt !== actualAlt) return
      if (requiredShift !== actualShift) return

      const target = e.target as HTMLElement
      const isInput =
        target.tagName === 'INPUT' ||
        target.tagName === 'TEXTAREA' ||
        target.isContentEditable

      // Allow shortcuts in inputs only if:
      // 1. It's a meta shortcut (Cmd/Ctrl)
      // 2. It's (meta OR ctrl) + alt
      const allowInInput =
        normalizedModifiers.meta ||
        (normalizedModifiers.alt && (normalizedModifiers.meta || normalizedModifiers.ctrl))

      if (!allowInInput && isInput) return

      e.preventDefault()
      callbackRef.current(e)
    }

    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [key, normalizedModifiers.meta, normalizedModifiers.alt, normalizedModifiers.shift, normalizedModifiers.ctrl])
}
