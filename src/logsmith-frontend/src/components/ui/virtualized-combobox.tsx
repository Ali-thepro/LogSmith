import { Button } from '@/components/ui/button'
import {
  Command,
  CommandEmpty,
  CommandGroup,
  CommandInput,
  CommandItem,
  CommandList,
} from '@/components/ui/command'
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from '@/components/ui/popover'
import { cn } from '@/lib/utils'
import { getKbdClasses } from '@/lib/platform'
import { useVirtualizer } from '@tanstack/react-virtual'
import { Check, ChevronsUpDown  } from 'lucide-react'
import * as React from 'react'

type Option = {
  value: string;
  label: string;
  group?: string;
  description?: string;
  badge?: string;
}

const ITEM_HEIGHT = 35

interface VirtualizedCommandProps {
  maxVisible: number;
  options: Option[];
  placeholder: string;
  selectedOption: string;
  onSelectOption?: (option: string) => void;
}

const OptionContent = ({ option }: { option: Option }) => (
  <div className="flex w-full items-center justify-between gap-2">
    <div className="min-w-0">
      <div className="truncate">{option.label}</div>
      {option.description && (
        <div className="truncate text-[11px] text-muted-foreground">
          {option.description}
        </div>
      )}
    </div>
    {option.badge && (
      <span className="rounded border border-border px-1.5 py-0.5 text-[10px] text-muted-foreground">
        {option.badge}
      </span>
    )}
  </div>
)

const VirtualizedCommand = ({
  maxVisible,
  options,
  placeholder,
  selectedOption,
  onSelectOption,
}: VirtualizedCommandProps) => {
  const [filteredOptions, setFilteredOptions] =
    React.useState<Option[]>(options)
  const [focusedIndex, setFocusedIndex] = React.useState(0)
  const [isKeyboardNavActive, setIsKeyboardNavActive] = React.useState(false)

  // Sync filteredOptions when options prop changes
  React.useEffect(() => {
    setFilteredOptions(options)
  }, [options])

  const parentRef = React.useRef<HTMLDivElement>(null)

  // eslint-disable-next-line react-hooks/incompatible-library
  const virtualizer = useVirtualizer({
    count: filteredOptions.length,
    getScrollElement: () => parentRef.current,
    estimateSize: () => ITEM_HEIGHT,
  })

  const virtualOptions = virtualizer.getVirtualItems()

  const scrollToIndex = (index: number) => {
    virtualizer.scrollToIndex(index, {
      align: 'center',
    })
  }

  const handleSearch = (search: string) => {
    setIsKeyboardNavActive(false)
    setFilteredOptions(
      options.filter((option) =>
        option.label.toLowerCase().includes(search.toLowerCase()),
      ),
    )
  }

  const handleKeyDown = (event: React.KeyboardEvent) => {
    switch (event.key) {
      case 'ArrowDown': {
        event.preventDefault()
        setIsKeyboardNavActive(true)
        setFocusedIndex((prev) => {
          const newIndex =
            prev === -1 || prev >= filteredOptions.length - 1
              ? 0
              : prev + 1
          scrollToIndex(newIndex)
          return newIndex
        })
        break
      }
      case 'ArrowUp': {
        event.preventDefault()
        setIsKeyboardNavActive(true)
        setFocusedIndex((prev) => {
          const newIndex =
            prev <= 0 ? filteredOptions.length - 1 : prev - 1
          scrollToIndex(newIndex)
          return newIndex
        })
        break
      }
      case 'Enter': {
        event.preventDefault()
        if (filteredOptions[focusedIndex]) {
          onSelectOption?.(filteredOptions[focusedIndex].value)
        }
        break
      }
      default:
        break
    }
  }

  const handleWheel = React.useCallback((e: React.WheelEvent) => {
    const el = parentRef.current
    if (!el) return
    el.scrollTop += e.deltaY
  }, [])

  React.useEffect(() => {
    if (selectedOption) {
      const option = filteredOptions.find(
        (option) => option.value === selectedOption,
      )
      if (option) {
        const index = filteredOptions.indexOf(option)
        setFocusedIndex(index)
        virtualizer.scrollToIndex(index, {
          align: 'center',
        })
      }
    }
  }, [selectedOption, filteredOptions, virtualizer])

  const dynamicHeight = Math.min(filteredOptions.length, maxVisible) * ITEM_HEIGHT + 10
  const isEmpty = filteredOptions.length === 0

  return (
    <Command shouldFilter={false} onKeyDown={handleKeyDown}>
      <CommandInput onValueChange={handleSearch} placeholder={placeholder} />
      {isEmpty ? (
        <CommandList className="max-h-none">
          <CommandEmpty>No item found.</CommandEmpty>
        </CommandList>
      ) : (
        <CommandList
          ref={parentRef}
          className="max-h-none"
          style={{
            height: `${dynamicHeight}px`,
            width: '100%',
            overflow: 'auto',
          }}
          onMouseDown={() => setIsKeyboardNavActive(false)}
          onMouseMove={() => setIsKeyboardNavActive(false)}
          onWheel={handleWheel}
        >
          <CommandGroup>
            <div
              style={{
                height: `${virtualizer.getTotalSize()}px`,
                width: '100%',
                position: 'relative',
              }}
            >
              {virtualOptions.map((virtualOption) => (
                <CommandItem
                  key={filteredOptions[virtualOption.index].value}
                  className={cn(
                    'absolute left-0 top-0 w-full bg-transparent',
                    focusedIndex === virtualOption.index &&
                      'bg-accent text-accent-foreground',
                    isKeyboardNavActive &&
                      focusedIndex !== virtualOption.index &&
                      'aria-selected:bg-transparent aria-selected:text-primary',
                    isKeyboardNavActive && 'pointer-events-none',
                  )}
                  style={{
                    height: `${virtualOption.size}px`,
                    transform: `translateY(${virtualOption.start}px)`,
                  }}
                  value={filteredOptions[virtualOption.index].value}
                  onMouseEnter={() =>
                    !isKeyboardNavActive && setFocusedIndex(virtualOption.index)
                  }
                  onMouseLeave={() => !isKeyboardNavActive && setFocusedIndex(-1)}
                  onSelect={onSelectOption}
                >
                  <Check
                    className={cn(
                      'mr-2 h-4 w-4',
                      selectedOption ===
                        filteredOptions[virtualOption.index].value
                        ? 'opacity-100'
                        : 'opacity-0',
                    )}
                  />
                  <OptionContent option={filteredOptions[virtualOption.index]} />
                </CommandItem>
              ))}
            </div>
          </CommandGroup>
        </CommandList>
      )}
    </Command>
  )
}

interface GroupedCommandProps {
  options: Option[];
  placeholder: string;
  selectedOption: string;
  onSelectOption?: (option: string) => void;
}

const GroupedCommand = ({
  options,
  placeholder,
  selectedOption,
  onSelectOption,
}: GroupedCommandProps) => {
  const [search, setSearch] = React.useState('')

  const filtered = React.useMemo(() => {
    if (!search) return options
    return options.filter((option) =>
      `${option.label} ${option.description ?? ''}`.toLowerCase().includes(search.toLowerCase()),
    )
  }, [options, search])

  const grouped = React.useMemo(() => {
    const map = new Map<string, Option[]>()
    for (const option of filtered) {
      const group = option.group ?? 'Options'
      const list = map.get(group) ?? []
      list.push(option)
      map.set(group, list)
    }
    return map
  }, [filtered])

  return (
    <Command shouldFilter={false}>
      <CommandInput onValueChange={setSearch} placeholder={placeholder} />
      {filtered.length === 0 ? (
        <CommandList className="max-h-none">
          <CommandEmpty>No item found.</CommandEmpty>
        </CommandList>
      ) : (
        <CommandList className="max-h-[260px]">
          {Array.from(grouped.entries()).map(([group, items]) => (
            <CommandGroup key={group} heading={group}>
              {items.map((option) => (
                <CommandItem
                  key={option.value}
                  value={option.value}
                  onSelect={onSelectOption}
                >
                  <Check
                    className={cn(
                      'mr-2 h-4 w-4',
                      selectedOption === option.value ? 'opacity-100' : 'opacity-0',
                    )}
                  />
                  <OptionContent option={option} />
                </CommandItem>
              ))}
            </CommandGroup>
          ))}
        </CommandList>
      )}
    </Command>
  )
}

export type VirtualizedComboboxOption = Option

interface VirtualizedComboboxProps {
  options: VirtualizedComboboxOption[];
  searchPlaceholder?: string;
  maxVisible?: number;
  className?: string;
  open?: boolean;
  onOpenChange?: (open: boolean) => void;
  footer?: React.ReactNode;
  value?: string;
  onChange?: (value: string) => void;
  shortcutHint?: string;
}

export function VirtualizedCombobox({
  options,
  searchPlaceholder = 'Search items...',
  maxVisible = 4,
  className,
  open: controlledOpen,
  onOpenChange,
  footer,
  value: controlledValue,
  onChange,
  shortcutHint,
}: VirtualizedComboboxProps) {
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
    [isControlled, onOpenChange],
  )

  const isValueControlled = controlledValue !== undefined
  const [internalSelectedOption, setInternalSelectedOption] = React.useState('')
  const selectedOption = isValueControlled ? controlledValue : internalSelectedOption

  const handleSelectOption = (currentValue: string) => {
    const newValue = currentValue === selectedOption ? '' : currentValue
    if (!isValueControlled) {
      setInternalSelectedOption(newValue)
    }
    if (newValue) {
      onChange?.(newValue)
    }
    setOpen(false)
  }

  const selectedLabel = options.find((opt) => opt.value === selectedOption)?.label
  const hasGroupedOptions = options.some((option) => option.group)

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          variant="outline"
          role="combobox"
          aria-expanded={open}
          className={cn('justify-between w-full', className)}
        >
          <span className="truncate">
            {selectedLabel ?? searchPlaceholder}
          </span>
          <span className="flex items-center gap-2 ml-2 shrink-0">
            {shortcutHint && (
              <kbd className={getKbdClasses()}>{shortcutHint}</kbd>
            )}
            <ChevronsUpDown className="h-4 w-4 opacity-50" />
          </span>
        </Button>
      </PopoverTrigger>
      <PopoverContent className="p-0 w-(--radix-popover-trigger-width)" align="start">
        <div className="flex flex-col">
          {hasGroupedOptions ? (
            <GroupedCommand
              options={options}
              placeholder={searchPlaceholder}
              selectedOption={selectedOption}
              onSelectOption={handleSelectOption}
            />
          ) : (
            <VirtualizedCommand
              maxVisible={maxVisible}
              options={options}
              placeholder={searchPlaceholder}
              selectedOption={selectedOption}
              onSelectOption={handleSelectOption}
            />
          )}
          {footer && (
            <div className="border-t p-1">
              {footer}
            </div>
          )}
        </div>
      </PopoverContent>
    </Popover>
  )
}
