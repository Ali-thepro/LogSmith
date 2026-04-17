import { useState } from 'react'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { QueryInput } from '@/components/logs/search-bar/QueryInput'
import { searchService } from '@/lib/api/services/search.service'
import type { AggregationRequest, FieldInfo } from '@/types'

vi.mock('@/lib/api/services/search.service', () => ({
  searchService: {
    getTopValues: vi.fn(),
  },
}))

vi.mock('@/hooks/useDebounce', () => ({
  useDebounce: <T,>(value: T) => value,
}))

const aggregationRequest: AggregationRequest = {
  serviceId: 'service-1',
}

function QueryInputHarness({
  fields,
  onSubmit,
  initialValue = '',
}: {
  fields: FieldInfo[]
  onSubmit: () => void
  initialValue?: string
}) {
  const [value, setValue] = useState(initialValue)

  return (
    <QueryInput
      value={value}
      onChange={setValue}
      onSubmit={onSubmit}
      fields={fields}
      aggregationRequest={aggregationRequest}
    />
  )
}

describe('QueryInput', () => {
  const mockedGetTopValues = vi.mocked(searchService.getTopValues)

  beforeEach(() => {
    mockedGetTopValues.mockReset()
    mockedGetTopValues.mockResolvedValue({
      field: 'level',
      values: [],
    })
  })

  it('submits plain text on Enter without selecting first suggestion', async () => {
    const onSubmit = vi.fn()
    const user = userEvent.setup()

    render(
      <QueryInputHarness
        onSubmit={onSubmit}
        fields={[
          { name: 'warnCode', type: 'keyword', searchable: true },
          { name: 'level', type: 'keyword', searchable: true },
        ]}
      />,
    )

    const input = screen.getByPlaceholderText(/search logs/i)
    await user.type(input, 'WARN')

    expect(screen.getByText('warnCode')).toBeInTheDocument()

    await user.keyboard('{Enter}')

    expect(onSubmit).toHaveBeenCalledTimes(1)
    expect(input).toHaveValue('WARN')
  })

  it('selects a suggestion with Enter only after arrow navigation', async () => {
    const onSubmit = vi.fn()
    const user = userEvent.setup()

    render(
      <QueryInputHarness
        onSubmit={onSubmit}
        fields={[{ name: 'level', type: 'keyword', searchable: true }]}
      />,
    )

    const input = screen.getByPlaceholderText(/search logs/i)
    await user.type(input, 'lev')

    expect(screen.getByText('level')).toBeInTheDocument()

    await user.keyboard('{ArrowDown}{Enter}')

    expect(onSubmit).not.toHaveBeenCalled()
    expect(input).toHaveValue('level:')
  })

  it('loads value suggestions immediately after selecting a field', async () => {
    const onSubmit = vi.fn()
    const user = userEvent.setup()

    mockedGetTopValues.mockResolvedValue({
      field: 'level',
      values: [
        { value: 'WARN', count: 9 },
        { value: 'ERROR', count: 4 },
      ],
    })

    render(
      <QueryInputHarness
        onSubmit={onSubmit}
        fields={[{ name: 'level', type: 'keyword', searchable: true }]}
      />,
    )

    const input = screen.getByPlaceholderText(/search logs/i)
    await user.type(input, 'lev')
    await user.keyboard('{ArrowDown}{Enter}')

    expect(input).toHaveValue('level:')

    await waitFor(() => {
      expect(mockedGetTopValues).toHaveBeenCalledWith(
        aggregationRequest,
        'level',
        10,
        expect.any(AbortSignal),
      )
    })

    await waitFor(() => {
      expect(screen.getByText('WARN')).toBeInTheDocument()
      expect(screen.getByText('ERROR')).toBeInTheDocument()
    })
  })

  it('submits on Enter in value dropdown unless a value was explicitly highlighted', async () => {
    const onSubmit = vi.fn()
    const user = userEvent.setup()

    mockedGetTopValues.mockResolvedValue({
      field: 'level',
      values: [{ value: 'WARN', count: 9 }],
    })

    render(
      <QueryInputHarness
        onSubmit={onSubmit}
        fields={[{ name: 'level', type: 'keyword', searchable: true }]}
      />,
    )

    const input = screen.getByPlaceholderText(/search logs/i)
    await user.type(input, 'lev')
    await user.keyboard('{ArrowDown}{Enter}')

    await waitFor(() => {
      expect(screen.getByText('WARN')).toBeInTheDocument()
    })

    await user.keyboard('{Enter}')

    expect(onSubmit).toHaveBeenCalledTimes(1)
    expect(input).toHaveValue('level:')
  })
})
