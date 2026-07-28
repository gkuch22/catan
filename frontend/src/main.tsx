import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'
import { redirectToSharedOrigin } from './sharedOrigin.ts'

const renderApp = () => {
  createRoot(document.getElementById('root')!).render(
    <StrictMode>
      <App />
    </StrictMode>,
  )
}

void redirectToSharedOrigin().then((redirected) => {
  if (!redirected) {
    renderApp()
  }
})
