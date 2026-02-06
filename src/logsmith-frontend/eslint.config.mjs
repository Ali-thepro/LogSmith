import js from '@eslint/js'
import globals from 'globals'
import react from 'eslint-plugin-react'
import reactHooks from 'eslint-plugin-react-hooks'
import reactRefresh from 'eslint-plugin-react-refresh'
import stylisticJs from '@stylistic/eslint-plugin'
import vitest from '@vitest/eslint-plugin'
import testingLibrary from 'eslint-plugin-testing-library'
import tseslint from 'typescript-eslint'
import tsParser from '@typescript-eslint/parser'
import { configs } from 'eslint-plugin-jest-dom'
import { defineConfig, globalIgnores } from 'eslint/config'

export default defineConfig([
  globalIgnores(['dist', 'node_modules', 'build', 'coverage', '2026-csc1097-hughec73-monksl5']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      js.configs.recommended,
      tseslint.configs.recommended,
      reactHooks.configs.flat.recommended,
      reactRefresh.configs.vite,
    ],
    languageOptions: {
      parser: tsParser,
      ecmaVersion: 2023,
      globals: globals.browser,
      sourceType: 'module',
    },
    settings: { react: { version: '19.2.0' } },
    plugins: {
      react,
      'react-hooks': reactHooks,
      '@stylistic/js': stylisticJs,
    },
    rules: {
      // Spread base rules first
      ...js.configs.recommended.rules,
      ...react.configs.recommended.rules,
      ...react.configs['jsx-runtime'].rules,
      ...reactHooks.configs.recommended.rules,
      // Then our overrides
      '@stylistic/js/indent': ['error', 2],
      '@stylistic/js/linebreak-style': ['error', 'unix'],
      '@stylistic/js/quotes': ['error', 'single'],
      '@stylistic/js/semi': ['error', 'never'],
      'no-unused-vars': 'off',
      '@typescript-eslint/no-unused-vars': ['error', { argsIgnorePattern: '^_', varsIgnorePattern: '^_' }],
      'no-undef': 'off',
      'eqeqeq': 'error',
      'no-trailing-spaces': 'error',
      'object-curly-spacing': ['error', 'always'],
      'arrow-spacing': ['error', { 'before': true, 'after': true }],
      'no-console': 'off',
      'eol-last': ['error', 'always'],
      'react/jsx-no-target-blank': 'off',
      'react/prop-types': 'off', // TypeScript handles prop validation
      'react-refresh/only-export-components': 'off',
    },
  },
  {
    files: ['**/*.test.{js,jsx}', '**/*.spec.{js,jsx}', 'tests/**/*.{js,jsx}', 'testSetup.js', 'src/mocks/**/*.{js,jsx}'],
    languageOptions: {
      parser: tsParser,
      ecmaVersion: 2023,
      sourceType: 'module',
      // globals: {
      //   test: 'readonly',
      //   expect: 'readonly',
      //   describe: 'readonly',
      //   beforeEach: 'readonly',
      //   afterEach: 'readonly',
      //   vi: 'readonly',
      //   beforeAll: 'readonly',
      //   afterAll: 'readonly',
      //   it: 'readonly',
      // },
    },
    plugins: {
      vitest,
      'testing-library': testingLibrary,
    },
    rules: {
      ...vitest.configs.recommended.rules,
    },
    ...configs['flat/recommended'],
    ...testingLibrary.configs['react/recommended'],
  },
])
