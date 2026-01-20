/**
 * Theme Store
 * Manages light/dark mode theme switching
 */

import { defineStore } from 'pinia'
import { ref, watch } from 'vue'

export const useThemeStore = defineStore('theme', () => {
  // Get initial theme from localStorage or default to light
  const isDark = ref(localStorage.getItem('theme') === 'dark')

  /**
   * Apply theme to document
   * @param {boolean} dark - Whether to apply dark theme
   */
  const applyTheme = (dark) => {
    document.documentElement.setAttribute('data-theme', dark ? 'dark' : 'light')
    localStorage.setItem('theme', dark ? 'dark' : 'light')
  }

  /**
   * Toggle between light and dark theme
   */
  const toggleTheme = () => {
    isDark.value = !isDark.value
  }

  /**
   * Set theme explicitly
   * @param {boolean} dark - Whether to set dark theme
   */
  const setTheme = (dark) => {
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
