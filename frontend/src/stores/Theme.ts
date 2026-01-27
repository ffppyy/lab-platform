/**
 * Theme Store
 * Manages light/dark mode theme switching
 */

import { defineStore } from 'pinia'
import { ref, watch } from 'vue'

export const useThemeStore = defineStore('theme', () => {
  // Get initial theme from localStorage or default to light
  const isDark = ref<boolean>(localStorage.getItem('theme') === 'dark')

  /**
   * Apply theme to document
   */
  const applyTheme = (dark: boolean): void => {
    document.documentElement.setAttribute('data-theme', dark ? 'dark' : 'light')
    localStorage.setItem('theme', dark ? 'dark' : 'light')
  }

  /**
   * Toggle between light and dark theme
   */
  const toggleTheme = (): void => {
    isDark.value = !isDark.value
  }

  /**
   * Set theme explicitly
   */
  const setTheme = (dark: boolean): void => {
    isDark.value = dark
  }

  // Watch for theme changes and apply them
  watch(isDark, (newValue) => {
    applyTheme(newValue)
  }, { immediate: true })

  return {
    isDark,
    toggleTheme,
    setTheme
  }
})
