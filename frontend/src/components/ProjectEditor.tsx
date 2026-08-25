import { useCallback, useEffect, useState } from 'react'
import { getProject } from '../services/projectService'
import type { Project } from '../types/project'
import ProjectForm from './ProjectForm'

interface ProjectEditorProps {
  id: number
  onCancel: () => void
  onSaved: (project: Project) => void
}

function ProjectEditor({ id, onCancel, onSaved }: ProjectEditorProps) {
  const [project, setProject] = useState<Project>()
  const [error, setError] = useState('')

  const loadProject = useCallback(async () => {
    setError('')
    setProject(undefined)
    try {
      setProject(await getProject(id))
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Project could not be loaded.')
    }
  }, [id])

  useEffect(() => {
    void loadProject()
  }, [loadProject])

  if (error) {
    return (
      <main className="mx-auto max-w-5xl px-5 py-14 sm:px-8">
        <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-rose-900">
          <h1 className="text-xl font-bold">Project could not be loaded</h1>
          <p className="mt-2 text-sm">{error}</p>
          <div className="mt-5 flex gap-3"><button type="button" onClick={() => void loadProject()} className="rounded-lg bg-rose-700 px-4 py-2 text-sm font-semibold text-white hover:bg-rose-800">Try again</button><button type="button" onClick={onCancel} className="rounded-lg border border-rose-300 bg-white px-4 py-2 text-sm font-semibold">Back to projects</button></div>
        </div>
      </main>
    )
  }

  if (!project) {
    return <main className="mx-auto max-w-5xl px-5 py-14 text-center text-slate-600 sm:px-8">Loading project...</main>
  }

  return <ProjectForm project={project} onCancel={onCancel} onSaved={onSaved} />
}

export default ProjectEditor
