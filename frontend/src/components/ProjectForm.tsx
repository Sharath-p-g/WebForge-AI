import { useEffect, useState } from 'react'
import { createProject, updateProject } from '../services/projectService'
import type { Project, ProjectRequest } from '../types/project'
import TagInput from './TagInput'

interface ProjectFormProps {
  project?: Project
  onCancel: () => void
  onSaved: (project: Project) => void
}

const emptyProject: ProjectRequest = {
  companyName: '',
  companyWebsite: '',
  industry: '',
  location: '',
  companyDescription: '',
  websiteGoal: '',
  targetAudience: '',
  requiredPages: [],
  requiredFeatures: [],
  designPreferences: '',
  referenceWebsites: [],
  competitorWebsites: [],
}

const inputClass = 'mt-2 w-full rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:ring-4 focus:ring-sky-100'

function toRequest(project?: Project): ProjectRequest {
  if (!project) return { ...emptyProject, requiredPages: [], requiredFeatures: [], referenceWebsites: [], competitorWebsites: [] }
  const { id: _id, status: _status, createdAt: _createdAt, updatedAt: _updatedAt, ...request } = project
  return request
}

function FieldError({ message }: { message?: string }) {
  return message ? <p className="mt-1.5 text-sm font-medium text-rose-600">{message}</p> : null
}

function ProjectForm({ project, onCancel, onSaved }: ProjectFormProps) {
  const [form, setForm] = useState<ProjectRequest>(() => toRequest(project))
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [requestError, setRequestError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const isEditing = Boolean(project)

  useEffect(() => {
    setForm(toRequest(project))
    setErrors({})
    setRequestError('')
  }, [project])

  const updateField = <K extends keyof ProjectRequest>(field: K, value: ProjectRequest[K]) => {
    setForm((current) => ({ ...current, [field]: value }))
  }

  const validate = () => {
    const nextErrors: Record<string, string> = {}
    const requiredFields: Array<["companyName" | "industry" | "location" | "websiteGoal" | "targetAudience", string]> = [
      ['companyName', 'Company name is required.'],
      ['industry', 'Industry is required.'],
      ['location', 'Location is required.'],
      ['websiteGoal', 'Website goal is required.'],
      ['targetAudience', 'Target audience is required.'],
    ]
    requiredFields.forEach(([field, message]) => {
      if (!form[field].trim()) nextErrors[field] = message
    })
    setErrors(nextErrors)
    return Object.keys(nextErrors).length === 0
  }

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setRequestError('')
    if (!validate()) return

    setIsSubmitting(true)
    try {
      const savedProject = project
        ? await updateProject(project.id, form)
        : await createProject(form)
      onSaved(savedProject)
    } catch (error) {
      setRequestError(error instanceof Error ? error.message : 'The project could not be saved.')
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <main className="mx-auto max-w-5xl px-5 py-10 sm:px-8 sm:py-14">
      <div className="border-b border-slate-200 pb-8">
        <button type="button" onClick={onCancel} className="text-sm font-semibold text-sky-700 hover:text-sky-900">← Back to projects</button>
        <p className="mt-6 text-sm font-semibold uppercase tracking-[0.16em] text-sky-700">{isEditing ? 'Project settings' : 'New client project'}</p>
        <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-950 sm:text-4xl">{isEditing ? `Edit ${project?.companyName}` : 'Create a project'}</h1>
        <p className="mt-3 max-w-2xl leading-7 text-slate-600">{isEditing ? 'Keep the client brief accurate as the project evolves.' : 'Capture the essential brief before you begin planning the website.'}</p>
      </div>

      <form noValidate onSubmit={(event) => void handleSubmit(event)} className="mt-8 space-y-6">
        {requestError && <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800">{requestError}</div>}

        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-7">
          <div className="border-b border-slate-100 pb-5">
            <p className="text-sm font-bold uppercase tracking-[0.14em] text-sky-700">01</p>
            <h2 className="mt-1 text-xl font-bold">Company information</h2>
          </div>
          <div className="mt-6 grid gap-5 sm:grid-cols-2">
            <label className="block text-sm font-semibold text-slate-700">Company Name <span className="text-rose-600">*</span><input value={form.companyName} onChange={(event) => updateField('companyName', event.target.value)} className={inputClass} placeholder="ABC Interiors" aria-invalid={Boolean(errors.companyName)} /></label>
            <label className="block text-sm font-semibold text-slate-700">Company Website<input value={form.companyWebsite} onChange={(event) => updateField('companyWebsite', event.target.value)} className={inputClass} placeholder="https://example.com" /></label>
            <FieldError message={errors.companyName} />
            <span />
            <label className="block text-sm font-semibold text-slate-700">Industry <span className="text-rose-600">*</span><input value={form.industry} onChange={(event) => updateField('industry', event.target.value)} className={inputClass} placeholder="Interior Design" aria-invalid={Boolean(errors.industry)} /></label>
            <label className="block text-sm font-semibold text-slate-700">Location <span className="text-rose-600">*</span><input value={form.location} onChange={(event) => updateField('location', event.target.value)} className={inputClass} placeholder="Chennai, Tamil Nadu" aria-invalid={Boolean(errors.location)} /></label>
            <FieldError message={errors.industry} />
            <FieldError message={errors.location} />
            <label className="block text-sm font-semibold text-slate-700 sm:col-span-2">Company Description<textarea value={form.companyDescription} onChange={(event) => updateField('companyDescription', event.target.value)} className={`${inputClass} min-h-28 resize-y`} placeholder="A concise overview of the company, its services, and clients." /></label>
          </div>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-7">
          <div className="border-b border-slate-100 pb-5">
            <p className="text-sm font-bold uppercase tracking-[0.14em] text-sky-700">02</p>
            <h2 className="mt-1 text-xl font-bold">Website requirements</h2>
          </div>
          <div className="mt-6 grid gap-6">
            <label className="block text-sm font-semibold text-slate-700">Website Goal <span className="text-rose-600">*</span><textarea value={form.websiteGoal} onChange={(event) => updateField('websiteGoal', event.target.value)} className={`${inputClass} min-h-28 resize-y`} placeholder="What should the website help this company achieve?" aria-invalid={Boolean(errors.websiteGoal)} /></label>
            <FieldError message={errors.websiteGoal} />
            <label className="block text-sm font-semibold text-slate-700">Target Audience <span className="text-rose-600">*</span><textarea value={form.targetAudience} onChange={(event) => updateField('targetAudience', event.target.value)} className={`${inputClass} min-h-24 resize-y`} placeholder="Who should the website speak to?" aria-invalid={Boolean(errors.targetAudience)} /></label>
            <FieldError message={errors.targetAudience} />
            <div><label className="block text-sm font-semibold text-slate-700">Required Pages</label><p className="mt-1 text-sm text-slate-500">Press Enter or use Add after each page.</p><div className="mt-2"><TagInput values={form.requiredPages} onChange={(values) => updateField('requiredPages', values)} placeholder="e.g. Home" addLabel="Add" /></div></div>
            <div><label className="block text-sm font-semibold text-slate-700">Required Features</label><p className="mt-1 text-sm text-slate-500">Add features the finished site must include.</p><div className="mt-2"><TagInput values={form.requiredFeatures} onChange={(values) => updateField('requiredFeatures', values)} placeholder="e.g. Contact form" addLabel="Add" /></div></div>
            <label className="block text-sm font-semibold text-slate-700">Design Preferences<textarea value={form.designPreferences} onChange={(event) => updateField('designPreferences', event.target.value)} className={`${inputClass} min-h-24 resize-y`} placeholder="e.g. Premium, modern, and minimal" /></label>
          </div>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-7">
          <div className="border-b border-slate-100 pb-5">
            <p className="text-sm font-bold uppercase tracking-[0.14em] text-sky-700">03</p>
            <h2 className="mt-1 text-xl font-bold">References</h2>
          </div>
          <div className="mt-6 grid gap-6">
            <div><label className="block text-sm font-semibold text-slate-700">Reference Websites</label><p className="mt-1 text-sm text-slate-500">Sites the client likes or wants to learn from.</p><div className="mt-2"><TagInput values={form.referenceWebsites} onChange={(values) => updateField('referenceWebsites', values)} placeholder="https://example.com" addLabel="Add" /></div></div>
            <div><label className="block text-sm font-semibold text-slate-700">Competitor Websites</label><p className="mt-1 text-sm text-slate-500">Sites that compete for a similar audience.</p><div className="mt-2"><TagInput values={form.competitorWebsites} onChange={(values) => updateField('competitorWebsites', values)} placeholder="https://competitor.com" addLabel="Add" /></div></div>
          </div>
        </section>

        <div className="flex flex-col-reverse gap-3 pb-8 sm:flex-row sm:justify-end">
          <button type="button" onClick={onCancel} disabled={isSubmitting} className="rounded-lg border border-slate-300 bg-white px-5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60">Cancel</button>
          <button type="submit" disabled={isSubmitting} className="rounded-lg bg-sky-600 px-5 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-sky-700 disabled:cursor-not-allowed disabled:opacity-60">{isSubmitting ? (isEditing ? 'Updating project...' : 'Creating project...') : (isEditing ? 'Save Changes' : 'Create Project')}</button>
        </div>
      </form>
    </main>
  )
}

export default ProjectForm
