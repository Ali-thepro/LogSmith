export interface ChartThemeColors {
  textColor: string
  lineColor: string
  tooltipBg: string
  tooltipBorder: string
  tooltipText: string
  sliderBorder: string
  sliderFill: string
  sliderBg: string
  handleBorder: string
  handleColor: string
  toolboxColor: string
  toolboxEmphasis: string
  brushFill: string
  brushBorder: string
}

export function getChartThemeColors(isDark: boolean): ChartThemeColors {
  return {
    textColor: isDark ? 'rgba(255,255,255,0.6)' : 'rgba(0,0,0,0.6)',
    lineColor: isDark ? 'rgba(255,255,255,0.1)' : 'rgba(0,0,0,0.1)',
    tooltipBg: isDark ? 'rgba(30,30,30,0.95)' : 'rgba(255,255,255,0.95)',
    tooltipBorder: isDark ? 'rgba(255,255,255,0.1)' : 'rgba(0,0,0,0.1)',
    tooltipText: isDark ? '#ddd' : '#333',
    sliderBorder: isDark ? 'rgba(255,255,255,0.15)' : 'rgba(0,0,0,0.15)',
    sliderFill: isDark ? 'rgba(100,100,255,0.15)' : 'rgba(59,130,246,0.15)',
    sliderBg: isDark ? 'rgba(255,255,255,0.05)' : 'rgba(0,0,0,0.05)',
    handleBorder: isDark ? 'rgba(100,100,255,0.5)' : 'rgba(59,130,246,0.5)',
    handleColor: isDark ? '#1a1a2e' : '#ffffff',
    toolboxColor: isDark ? 'rgba(255,255,255,0.5)' : 'rgba(0,0,0,0.5)',
    toolboxEmphasis: isDark ? 'rgba(100,100,255,0.8)' : 'rgba(59,130,246,0.8)',
    brushFill: isDark ? 'rgba(100,100,255,0.1)' : 'rgba(59,130,246,0.1)',
    brushBorder: isDark ? 'rgba(100,100,255,0.4)' : 'rgba(59,130,246,0.4)',
  }
}
