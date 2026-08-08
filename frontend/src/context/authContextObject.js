import { createContext } from 'react'

// Kept apart from AuthProvider so the provider module only exports a component
// (required for React Fast Refresh).
export const AuthContext = createContext(null)
