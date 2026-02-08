import * as React from 'react'
import * as Popover from '@radix-ui/react-popover'
import { Command as CommandPrimitive } from 'cmdk'
import { Check, ChevronsUpDown, Search } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface ComboboxOption {
  value: string
  label: string
}

export interface ComboboxProps {
  options: ComboboxOption[]
  value?: string | null
  onChange: (value: string | null) => void
  placeholder?: string
  searchPlaceholder?: string
  emptyMessage?: string
  disabled?: boolean
  className?: string
  'aria-label'?: string
  children?: React.ReactNode
  // Optional controlled open state
  open?: boolean
  // Optional callback when open state changes
  onOpenChange?: (open: boolean) => void
}

interface ComboboxContextValue {
  open: boolean
  setOpen: (open: boolean) => void
  value: string | null
  onSelect: (value: string) => void
  searchQuery: string
  setSearchQuery: (query: string) => void
  filteredOptions: ComboboxOption[]
  highlightedIndex: number
  setHighlightedIndex: (index: number) => void
  searchInputRef: React.RefObject<HTMLInputElement | null>
}

const ComboboxContext = React.createContext<ComboboxContextValue | null>(null)

function useComboboxContext() {
  const context = React.useContext(ComboboxContext)
  if (!context) {
    throw new Error('Combobox components must be used within a Combobox')
  }
  return context
}

function Combobox({
  options,
  value = null,
  onChange,
  placeholder = 'Select...',
  searchPlaceholder = 'Search...',
  emptyMessage = 'No results found.',
  disabled = false,
  className,
  'aria-label': ariaLabel,
  children,
  open: controlledOpen,
  onOpenChange,
}: ComboboxProps) {
  const [internalOpen, setInternalOpen] = React.useState(false)
  const isControlled = controlledOpen !== undefined
  const open = isControlled ? controlledOpen : internalOpen
  const setOpen = React.useCallback(
    (nextOpen: boolean) => {
      if (!isControlled) {
        setInternalOpen(nextOpen)
      }
      onOpenChange?.(nextOpen)
    },
    [isControlled, onOpenChange]
  )
  const [searchQuery, setSearchQuery] = React.useState('')
  const [highlightedIndex, setHighlightedIndex] = React.useState(-1)
  const searchInputRef = React.useRef<HTMLInputElement>(null)

  const selectedOption = React.useMemo(
    () => options.find((opt) => opt.value === value),
    [options, value]
  )

  const filteredOptions = React.useMemo(() => {
    if (!searchQuery) return options
    return options.filter((opt) =>
      opt.label.toLowerCase().includes(searchQuery.toLowerCase())
    )
  }, [options, searchQuery])

  React.useEffect(() => {
    if (!open) {
      setSearchQuery('')
      setHighlightedIndex(-1)
    }
  }, [open])

  const handleSelect = React.useCallback(
    (optionValue: string) => {
      onChange(optionValue === value ? null : optionValue)
      setOpen(false)
    },
    [onChange, value, setOpen]
  )

  const contextValue = React.useMemo(
    () => ({
      open,
      setOpen,
      value,
      onSelect: handleSelect,
      searchQuery,
      setSearchQuery,
      filteredOptions,
      highlightedIndex,
      setHighlightedIndex,
      searchInputRef,
    }),
    [open, value, handleSelect, searchQuery, filteredOptions, highlightedIndex, setOpen]
  )

  const displayValue = selectedOption?.label ?? placeholder

  return (
    <ComboboxContext.Provider value={contextValue}>
      <Popover.Root open={open} onOpenChange={setOpen}>
        {children ?? (
          <>
            <ComboboxTrigger
              disabled={disabled}
              className={className}
              aria-label={ariaLabel}
            >
              <span className={cn(!selectedOption && 'text-muted-foreground')}>
                {displayValue}
              </span>
              <ChevronsUpDown className="ml-2 h-4 w-4 shrink-0 opacity-50" />
            </ComboboxTrigger>
            <ComboboxContent>
              <ComboboxInput placeholder={searchPlaceholder} />
              <ComboboxList>
                <ComboboxEmpty>{emptyMessage}</ComboboxEmpty>
                {filteredOptions.map((option) => (
                  <ComboboxItem key={option.value} value={option.value}>
                    {option.label}
                  </ComboboxItem>
                ))}
              </ComboboxList>
            </ComboboxContent>
          </>
        )}
      </Popover.Root>
    </ComboboxContext.Provider>
  )
}

const ComboboxTrigger = React.forwardRef<
  HTMLButtonElement,
  React.ButtonHTMLAttributes<HTMLButtonElement>
>(({ className, children, ...props }, ref) => {
  return (
    <Popover.Trigger asChild>
      <button
        ref={ref}
        role="combobox"
        type="button"
        className={cn(
          'flex h-10 w-full items-center justify-between rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background',
          'placeholder:text-muted-foreground',
          'focus:outline-none focus:ring-2 focus:ring-ring focus:ring-offset-2',
          'disabled:cursor-not-allowed disabled:opacity-50',
          className
        )}
        {...props}
      >
        {children}
      </button>
    </Popover.Trigger>
  )
})
ComboboxTrigger.displayName = 'ComboboxTrigger'

function ComboboxContent({
  className,
  children,
}: {
  className?: string
  children: React.ReactNode
}) {
  const { searchInputRef } = useComboboxContext()

  return (
    <Popover.Portal>
      <Popover.Content
        className={cn(
          'z-50 min-w-(--radix-popover-trigger-width) rounded-md border bg-popover p-0 text-popover-foreground shadow-md outline-none',
          'data-[state=open]:animate-in data-[state=closed]:animate-out',
          'data-[state=closed]:fade-out-0 data-[state=open]:fade-in-0',
          'data-[state=closed]:zoom-out-95 data-[state=open]:zoom-in-95',
          'data-[side=bottom]:slide-in-from-top-2 data-[side=top]:slide-in-from-bottom-2',
          className
        )}
        sideOffset={4}
        align="start"
        onOpenAutoFocus={(e) => {
          e.preventDefault()
          searchInputRef.current?.focus()
        }}
      >
        <CommandPrimitive shouldFilter={false}>
          {children}
        </CommandPrimitive>
      </Popover.Content>
    </Popover.Portal>
  )
}

function ComboboxInput({
  placeholder,
  className,
}: {
  placeholder?: string
  className?: string
}) {
  const {
    searchQuery,
    setSearchQuery,
    filteredOptions,
    highlightedIndex,
    setHighlightedIndex,
    onSelect,
    setOpen,
    searchInputRef,
  } = useComboboxContext()

  const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    switch (e.key) {
      case 'ArrowDown':
        e.preventDefault()
        setHighlightedIndex(
          filteredOptions.length === 0
            ? -1
            : highlightedIndex + 1 >= filteredOptions.length
              ? 0
              : highlightedIndex + 1
        )
        break
      case 'ArrowUp':
        e.preventDefault()
        setHighlightedIndex(
          filteredOptions.length === 0
            ? -1
            : highlightedIndex - 1 < 0
              ? filteredOptions.length - 1
              : highlightedIndex - 1
        )
        break
      case 'Enter':
        e.preventDefault()
        if (
          highlightedIndex >= 0 &&
          highlightedIndex < filteredOptions.length
        ) {
          onSelect(filteredOptions[highlightedIndex].value)
        }
        break
      case 'Escape':
        e.preventDefault()
        setOpen(false)
        break
    }
  }

  return (
    <div className="flex items-center border-b px-3" data-cmdk-input-wrapper="">
      <Search className="mr-2 h-4 w-4 shrink-0 opacity-50" />
      <input
        ref={searchInputRef}
        type="text"
        placeholder={placeholder}
        value={searchQuery}
        onChange={(e) => {
          setSearchQuery(e.target.value)
          setHighlightedIndex(-1)
        }}
        onKeyDown={handleKeyDown}
        className={cn(
          'flex h-10 w-full rounded-md bg-transparent py-3 text-sm outline-none',
          'placeholder:text-muted-foreground',
          'disabled:cursor-not-allowed disabled:opacity-50',
          className
        )}
      />
    </div>
  )
}

function ComboboxList({
  className,
  children,
}: {
  className?: string
  children: React.ReactNode
}) {
  return (
    <div
      role="listbox"
      className={cn('max-h-60 overflow-y-auto p-1', className)}
    >
      {children}
    </div>
  )
}

function ComboboxItem({
  value: itemValue,
  className,
  children,
}: {
  value: string
  className?: string
  children: React.ReactNode
}) {
  const ctx = useComboboxContext()
  const isSelected = itemValue === ctx.value
  const index = ctx.filteredOptions.findIndex((o) => o.value === itemValue)
  const isHighlighted = index === ctx.highlightedIndex

  // Hide item when it's not in filtered results
  if (index === -1 && ctx.searchQuery) return null

  return (
    <div
      role="option"
      aria-selected={isSelected}
      data-highlighted={isHighlighted || undefined}
      className={cn(
        'relative flex cursor-pointer select-none items-center rounded-sm px-2 py-1.5 text-sm outline-none',
        isHighlighted && 'bg-accent text-accent-foreground',
        isSelected && 'font-medium',
        className
      )}
      onMouseEnter={() => ctx.setHighlightedIndex(index)}
      onMouseDown={(e) => {
        e.preventDefault()
        ctx.onSelect(itemValue)
      }}
    >
      <Check
        className={cn(
          'mr-2 h-4 w-4',
          isSelected ? 'opacity-100' : 'opacity-0'
        )}
      />
      {children}
    </div>
  )
}

function ComboboxEmpty({
  children,
}: {
  children: React.ReactNode
}) {
  const { filteredOptions } = useComboboxContext()

  if (filteredOptions.length > 0) return null

  return (
    <div className="py-6 text-center text-sm text-muted-foreground">
      {children}
    </div>
  )
}

export {
  Combobox,
  ComboboxTrigger,
  ComboboxContent,
  ComboboxInput,
  ComboboxList,
  ComboboxItem,
  ComboboxEmpty,
}
