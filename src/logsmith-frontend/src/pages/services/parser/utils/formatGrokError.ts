export function formatGrokError(error: string): string {
  if (error.includes('Illegal repetition') || error.includes('PatternSyntaxException')) {
    const match = error.match(/Illegal repetition near index (\d+)/)
    if (match) {
      return `Grok pattern compilation error: invalid syntax near position ${match[1]}. Check for empty field names (e.g., %{PATTERN:} should be %{PATTERN:field_name} or %{PATTERN}).`
    }
    return 'Grok pattern compilation error: the pattern contains invalid regex syntax. Check your pattern and custom patterns.'
  }
  if (error.includes('No match found')) {
    return 'No match: the grok pattern did not match this log line.'
  }
  return error
}
