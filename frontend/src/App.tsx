import { useEffect, useState } from 'react'
import AppShell from './components/AppShell'
import Dashboard from './components/Dashboard'
import ProjectDetails from './components/ProjectDetails'
import ProjectEditor from './components/ProjectEditor'
import ProjectForm from './components/ProjectForm'

type Route =
  | { page: 'dashboard' }
  | { page: 'create' }
  | { page: 'details'; id: number }
  | { page: 'edit'; id: number }

function readRoute(): Route {
  const path = window.location.hash.slice(1) || '/'
  if (path === '/projects/new') return { page: 'create' }

  const projectMatch = path.match(/^\/projects\/(\d+)(\/edit)?$/)
  if (projectMatch) {
    const id = Number(projectMatch[1])
    return projectMatch[2] ? { page: 'edit', id } : { page: 'details', id }
  }

  return { page: 'dashboard' }
}

function App() {
  const [route, setRoute] = useState<Route>(readRoute)

  useEffect(() => {
    const handleHashChange = () => setRoute(readRoute())
    window.addEventListener('hashchange', handleHashChange)
    return () => window.removeEventListener('hashchange', handleHashChange)
  }, [])

  const navigate = (path: string) => {
    const nextHash = `#${path}`
    if (window.location.hash === nextHash) {
      setRoute(readRoute())
      return
    }
    window.location.hash = path
  }

  let page
  if (route.page === 'create') {
    page = <ProjectForm onCancel={() => navigate('/')} onSaved={(project) => navigate(`/projects/${project.id}`)} />
  } else if (route.page === 'details') {
    page = <ProjectDetails id={route.id} onBack={() => navigate('/')} onEdit={() => navigate(`/projects/${route.id}/edit`)} onDeleted={() => navigate('/')} />
  } else if (route.page === 'edit') {
    page = <ProjectEditor id={route.id} onCancel={() => navigate(`/projects/${route.id}`)} onSaved={(project) => navigate(`/projects/${project.id}`)} />
  } else {
    page = <Dashboard onCreate={() => navigate('/projects/new')} onViewProject={(id) => navigate(`/projects/${id}`)} />
  }

  return <AppShell onNavigate={navigate}>{page}</AppShell>
}

export default App
