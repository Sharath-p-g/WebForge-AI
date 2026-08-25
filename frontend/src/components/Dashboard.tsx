import { useCallback, useEffect, useState } from 'react'
import { getProjects } from '../services/projectService'
import type { Project } from '../types/project'
import { formatDate } from '../utils/formatters'
import StatusBadge from './StatusBadge'

interface DashboardProps {
  onCreate: () => void
  onViewProject: (id: number) => void
}

function Dashboard({ onCreate, onViewProject }: DashboardProps) {
  const [projects, setProjects] = useState<Project[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')

  const loadProjects = useCallback(async () => {
    setIsLoading(true)
    setError('')
    try {
      setProjects(await getProjects())
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Projects could not be loaded.')
    } finally {
      setIsLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadProjects()
  }, [loadProjects])

  return (
    <main className="mx-auto max-w-7xl px-5 py-10 sm:px-8 sm:py-14">
      <div className="flex flex-col gap-5 border-b border-slate-200 pb-8 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="mb-2 text-sm font-semibold uppercase tracking-[0.16em] text-sky-700">Workspace</p>
          <h1 className="text-3xl font-bold tracking-tight text-slate-950 sm:text-4xl">Client projects</h1>
          <p className="mt-3 max-w-2xl text-base leading-7 text-slate-600">Capture client requirements and keep every website project organized in one place.</p>
        </div>
        <button type="button" onClick={onCreate} className="w-full rounded-lg bg-sky-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-sky-700 sm:w-auto">
          + Create New Project
        </button>
      </div>

      {isLoading && <p className="py-14 text-center text-slate-600">Loading projects...</p>}

      {!isLoading && error && (
        <div className="mt-8 rounded-xl border border-rose-200 bg-rose-50 p-5 text-rose-900">
          <p className="font-semibold">Projects could not be loaded</p>
          <p className="mt-1 text-sm">{error}</p>
          <button type="button" onClick={() => void loadProjects()} className="mt-4 rounded-lg border border-rose-300 bg-white px-3 py-2 text-sm font-semibold hover:bg-rose-100">Try again</button>
        </div>
      )}

      {!isLoading && !error && projects.length === 0 && (
        <section className="mt-10 rounded-2xl border border-dashed border-slate-300 bg-white px-6 py-16 text-center shadow-sm">
          <div className="mx-auto grid h-12 w-12 place-items-center rounded-xl bg-sky-50 text-xl text-sky-700">+</div>
          <h2 className="mt-5 text-xl font-bold">Create your first client project</h2>
          <p className="mx-auto mt-2 max-w-md text-sm leading-6 text-slate-600">Add the company details, website requirements, and references you need to plan the project confidently.</p>
          <button type="button" onClick={onCreate} className="mt-6 rounded-lg bg-sky-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-sky-700">Create New Project</button>
        </section>
      )}

      {!isLoading && !error && projects.length > 0 && (
        <section className="mt-8 grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {projects.map((project) => (
            <article key={project.id} className="flex min-h-64 flex-col rounded-2xl border border-slate-200 bg-white p-6 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md">
              <div className="flex items-start justify-between gap-4">
                <div className="min-w-0">
                  <h2 className="truncate text-lg font-bold text-slate-950">{project.companyName}</h2>
                  <p className="mt-1 text-sm text-slate-500">{project.industry}</p>
                </div>
                <StatusBadge status={project.status} />
              </div>
              <dl className="mt-7 space-y-3 text-sm">
                <div className="flex items-center justify-between gap-4">
                  <dt className="text-slate-500">Location</dt>
                  <dd className="truncate text-right font-medium text-slate-800">{project.location}</dd>
                </div>
                <div className="flex items-center justify-between gap-4">
                  <dt className="text-slate-500">Created</dt>
                  <dd className="font-medium text-slate-800">{formatDate(project.createdAt)}</dd>
                </div>
              </dl>
              <button type="button" onClick={() => onViewProject(project.id)} className="mt-auto pt-8 text-left text-sm font-bold text-sky-700 hover:text-sky-900">View Project <span aria-hidden="true">→</span></button>
            </article>
          ))}
        </section>
      )}
    </main>
  )
}

export default Dashboard
