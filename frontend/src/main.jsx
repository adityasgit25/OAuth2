// Entry point for the React app.
// This file mounts the whole application into the <div id="root"> from index.html.
import React from 'react'
import ReactDOM from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import App from './App'
import './styles.css'

ReactDOM.createRoot(document.getElementById('root')).render(
  // StrictMode helps catch common problems during development.
  <React.StrictMode>
    {/* BrowserRouter enables client-side routing so page changes do not reload the browser. */}
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </React.StrictMode>
)
