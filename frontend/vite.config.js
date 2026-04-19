// Vite configuration for the React frontend development server and build process.
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  // Enables React-specific transform support inside Vite.
  plugins: [react()],
  server: {
    // The local frontend runs on port 5173 during development.
    port: 5173
  }
})
