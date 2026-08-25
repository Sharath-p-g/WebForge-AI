import { useCallback, useEffect, useState } from 'react'

import {
  deleteProject,
  generateBlueprint,
  generateWebsite,
  generateWebsiteSpecification,
  getBlueprint,
  getGeneratedWebsite,
  getProject,
  getResearch,
  getWebsiteSpecification,
  startResearch,
  exportWebsite,
  getWebsitePreviewUrl,
  validateWebsite,
  buildCompleteWebsite,
} from '../services/projectService'

import type {
  Blueprint,
  BuildValidationResult,
  GeneratedWebsite,
  Project,
  Research,
  WebsiteBuildResult,
  WebsiteSpecification,
} from '../types/project'

import { formatDateTime } from '../utils/formatters'
import StatusBadge from './StatusBadge'

interface ProjectDetailsProps {
  id: number
  onBack: () => void
  onEdit: () => void
  onDeleted: () => void
}

/* =========================================================
   SMALL UI COMPONENTS
   ========================================================= */

function DetailBlock({
  label,
  children,
}: {
  label: string
  children: React.ReactNode
}) {
  return (
    <div>
      <dt className="text-xs font-bold uppercase tracking-[0.12em] text-slate-500">
        {label}
      </dt>

      <dd className="mt-2 text-sm leading-6 text-slate-800">
        {children}
      </dd>
    </div>
  )
}

function ValueList({
  values,
  linkValues = false,
}: {
  values: string[]
  linkValues?: boolean
}) {
  if (values.length === 0) {
    return (
      <p className="text-sm text-slate-500">
        None added
      </p>
    )
  }

  return (
    <ul className="flex flex-wrap gap-2">
      {values.map((value, index) => (
        <li
          key={`${value}-${index}`}
          className="rounded-lg bg-slate-100 px-3 py-1.5 text-sm text-slate-700"
        >
          {linkValues ? (
            <a
              href={value}
              target="_blank"
              rel="noreferrer"
              className="break-all font-medium text-sky-700 hover:text-sky-900 hover:underline"
            >
              {value}
            </a>
          ) : (
            value
          )}
        </li>
      ))}
    </ul>
  )
}

function ContentSection({
  title,
  content,
}: {
  title: string
  content: string
}) {
  return (
    <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-7">
      <h2 className="text-lg font-bold text-slate-950">
        {title}
      </h2>

      <div className="mt-4 whitespace-pre-line text-sm leading-7 text-slate-700">
        {content || 'No information was generated for this section.'}
      </div>
    </section>
  )
}

function ResearchStatusBadge({
  status,
}: {
  status: Research['status']
}) {
  const styles: Record<Research['status'], string> = {
    PENDING:
      'bg-amber-100 text-amber-800 border-amber-200',
    IN_PROGRESS:
      'bg-blue-100 text-blue-800 border-blue-200',
    COMPLETED:
      'bg-emerald-100 text-emerald-800 border-emerald-200',
    FAILED:
      'bg-rose-100 text-rose-800 border-rose-200',
  }

  return (
    <span
      className={`inline-flex items-center rounded-full border px-3 py-1 text-xs font-bold uppercase tracking-wide ${styles[status]}`}
    >
      {status.replace('_', ' ')}
    </span>
  )
}

type PipelineStatus =
  | 'completed'
  | 'ready'
  | 'locked'
  | 'running'
  | 'failed'

function PipelineStep({
  number,
  title,
  description,
  status,
  children,
}: {
  number: number
  title: string
  description: string
  status: PipelineStatus
  children?: React.ReactNode
}) {
  const statusStyles = {
    completed:
      'border-emerald-200 bg-emerald-50',
    ready:
      'border-sky-200 bg-sky-50',
    locked:
      'border-slate-200 bg-slate-50',
    running:
      'border-blue-200 bg-blue-50',
    failed:
      'border-rose-200 bg-rose-50',
  }

  const badgeStyles = {
    completed:
      'bg-emerald-100 text-emerald-800',
    ready:
      'bg-sky-100 text-sky-800',
    locked:
      'bg-slate-200 text-slate-600',
    running:
      'bg-blue-100 text-blue-800',
    failed:
      'bg-rose-100 text-rose-800',
  }

  const labels = {
    completed: 'Completed',
    ready: 'Ready',
    locked: 'Locked',
    running: 'Running',
    failed: 'Failed',
  }

  return (
    <div
      className={`rounded-2xl border p-5 ${statusStyles[status]}`}
    >
      <div className="flex flex-col gap-4 sm:flex-row sm:items-start">
        <div
          className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-full text-sm font-bold ${badgeStyles[status]}`}
        >
          {status === 'completed'
            ? '✓'
            : status === 'running'
              ? '…'
              : number}
        </div>

        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-3">
            <h3 className="text-base font-bold text-slate-950">
              {title}
            </h3>

            <span
              className={`rounded-full px-2.5 py-1 text-[11px] font-bold uppercase tracking-wide ${badgeStyles[status]}`}
            >
              {labels[status]}
            </span>
          </div>

          <p className="mt-1 text-sm text-slate-600">
            {description}
          </p>

          {children && (
            <div className="mt-4">
              {children}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}

/* =========================================================
   PROJECT DETAILS
   ========================================================= */

function ProjectDetails({
  id,
  onBack,
  onEdit,
  onDeleted,
}: ProjectDetailsProps) {
  const [project, setProject] = useState<Project>()

  const [research, setResearch] = useState<Research>()
  const [blueprint, setBlueprint] = useState<Blueprint>()
  const [specification, setSpecification] =
    useState<WebsiteSpecification>()
  const [generatedWebsite, setGeneratedWebsite] =
    useState<GeneratedWebsite>()

  const [validation, setValidation] =
    useState<BuildValidationResult>()

  const [buildResult, setBuildResult] =
    useState<WebsiteBuildResult>()

  const [error, setError] = useState('')

  const [researchLoadError, setResearchLoadError] =
    useState('')

  const [blueprintLoadError, setBlueprintLoadError] =
    useState('')

  const [specificationLoadError, setSpecificationLoadError] =
    useState('')

  const [websiteLoadError, setWebsiteLoadError] =
    useState('')

  const [showDeleteConfirmation, setShowDeleteConfirmation] =
    useState(false)

  const [isDeleting, setIsDeleting] =
    useState(false)

  const [deleteError, setDeleteError] =
    useState('')

  const [isResearching, setIsResearching] =
    useState(false)

  const [researchMessage, setResearchMessage] =
    useState('')

  const [researchError, setResearchError] =
    useState('')

  const [isGeneratingBlueprint, setIsGeneratingBlueprint] =
    useState(false)

  const [blueprintMessage, setBlueprintMessage] =
    useState('')

  const [blueprintError, setBlueprintError] =
    useState('')

  const [isGeneratingSpecification, setIsGeneratingSpecification] =
    useState(false)

  const [specificationMessage, setSpecificationMessage] =
    useState('')

  const [specificationError, setSpecificationError] =
    useState('')

  const [isGeneratingWebsite, setIsGeneratingWebsite] =
    useState(false)

  const [websiteMessage, setWebsiteMessage] =
    useState('')

  const [websiteError, setWebsiteError] =
    useState('')

  const [isExporting, setIsExporting] =
    useState(false)

  const [exportMessage, setExportMessage] =
    useState('')

  const [exportError, setExportError] =
    useState('')

  const [exportResult, setExportResult] =
    useState<Awaited<ReturnType<typeof exportWebsite>>>()

  const [isValidating, setIsValidating] =
    useState(false)

  const [validationError, setValidationError] =
    useState('')

  const [isBuilding, setIsBuilding] =
    useState(false)

  const [buildError, setBuildError] =
    useState('')

  /* =======================================================
     LOADERS
     ======================================================= */

  const loadProject = useCallback(async () => {
    setError('')

    try {
      const loadedProject = await getProject(id)
      setProject(loadedProject)
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : 'Project could not be loaded.',
      )
    }
  }, [id])

  const loadResearch = useCallback(async () => {
    setResearchLoadError('')

    try {
      const loadedResearch = await getResearch(id)
      setResearch(loadedResearch)
    } catch (requestError) {
      setResearch(undefined)

      setResearchLoadError(
        requestError instanceof Error
          ? requestError.message
          : 'Research could not be loaded.',
      )
    }
  }, [id])

  const loadBlueprint = useCallback(async () => {
    setBlueprintLoadError('')

    try {
      const loadedBlueprint = await getBlueprint(id)
      setBlueprint(loadedBlueprint)
    } catch (requestError) {
      setBlueprint(undefined)

      setBlueprintLoadError(
        requestError instanceof Error
          ? requestError.message
          : 'Blueprint could not be loaded.',
      )
    }
  }, [id])

  const loadSpecification = useCallback(async () => {
    setSpecificationLoadError('')

    try {
      const loadedSpecification =
        await getWebsiteSpecification(id)

      setSpecification(loadedSpecification)
    } catch (requestError) {
      setSpecification(undefined)

      setSpecificationLoadError(
        requestError instanceof Error
          ? requestError.message
          : 'Website specification could not be loaded.',
      )
    }
  }, [id])

  const loadGeneratedWebsite = useCallback(async () => {
    setWebsiteLoadError('')

    try {
      const website =
        await getGeneratedWebsite(id)

      setGeneratedWebsite(website)
    } catch (requestError) {
      setGeneratedWebsite(undefined)

      setWebsiteLoadError(
        requestError instanceof Error
          ? requestError.message
          : 'Generated website could not be loaded.',
      )
    }
  }, [id])

  /* =======================================================
     INITIAL LOAD
     ======================================================= */

  useEffect(() => {
    void loadProject()
    void loadResearch()
    void loadBlueprint()
    void loadSpecification()
    void loadGeneratedWebsite()
  }, [
    loadProject,
    loadResearch,
    loadBlueprint,
    loadSpecification,
    loadGeneratedWebsite,
  ])

  /* =======================================================
     RESEARCH
     ======================================================= */

  const handleStartResearch = async () => {
    setResearchMessage('')
    setResearchError('')
    setIsResearching(true)

    try {
      const response = await startResearch(id)

      setResearchMessage(response.message)

      await Promise.all([
        loadProject(),
        loadResearch(),
      ])
    } catch (requestError) {
      setResearchError(
        requestError instanceof Error
          ? requestError.message
          : 'The research request could not be started.',
      )
    } finally {
      setIsResearching(false)
    }
  }

  /* =======================================================
     BLUEPRINT
     ======================================================= */

  const handleGenerateBlueprint = async () => {
    setBlueprintMessage('')
    setBlueprintError('')
    setIsGeneratingBlueprint(true)

    try {
      const response = await generateBlueprint(id)

      setBlueprintMessage(response.message)

      await Promise.all([
        loadProject(),
        loadBlueprint(),
      ])
    } catch (requestError) {
      setBlueprintError(
        requestError instanceof Error
          ? requestError.message
          : 'The blueprint could not be generated.',
      )
    } finally {
      setIsGeneratingBlueprint(false)
    }
  }

  /* =======================================================
     SPECIFICATION
     ======================================================= */

  const handleGenerateSpecification = async () => {
    setSpecificationMessage('')
    setSpecificationError('')
    setIsGeneratingSpecification(true)

    try {
      const response =
        await generateWebsiteSpecification(id)

      setSpecification(response)
      setSpecificationMessage(
        'Website specification generated successfully.',
      )

      await loadProject()
    } catch (requestError) {
      setSpecificationError(
        requestError instanceof Error
          ? requestError.message
          : 'The website specification could not be generated.',
      )
    } finally {
      setIsGeneratingSpecification(false)
    }
  }

  /* =======================================================
     WEBSITE GENERATION
     ======================================================= */

  const handleGenerateWebsite = async () => {
    setWebsiteMessage('')
    setWebsiteError('')
    setIsGeneratingWebsite(true)

    try {
      const response =
        await generateWebsite(id)

      setGeneratedWebsite(response)

      setWebsiteMessage(
        'Website generated successfully.',
      )

      await loadProject()
    } catch (requestError) {
      setWebsiteError(
        requestError instanceof Error
          ? requestError.message
          : 'The website could not be generated.',
      )
    } finally {
      setIsGeneratingWebsite(false)
    }
  }

  /* =======================================================
     EXPORT
     ======================================================= */

  const handleExportWebsite = async () => {
    setExportMessage('')
    setExportError('')
    setExportResult(undefined)
    setIsExporting(true)

    try {
      const response = await exportWebsite(id)

      setExportResult(response)

      if (response.success) {
        setExportMessage(
          `Website exported successfully. ${response.filesExported} files exported.`,
        )
      } else {
        setExportError(
          'The website export did not complete successfully.',
        )
      }

      await Promise.all([
        loadProject(),
        loadGeneratedWebsite(),
      ])
    } catch (requestError) {
      setExportError(
        requestError instanceof Error
          ? requestError.message
          : 'The website could not be exported.',
      )
    } finally {
      setIsExporting(false)
    }
  }

  /* =======================================================
     VALIDATION
     ======================================================= */

  const handleValidateWebsite = async () => {
    setValidation(undefined)
    setValidationError('')
    setIsValidating(true)

    try {
      const result =
        await validateWebsite(id)

      setValidation(result)

      await loadProject()
    } catch (requestError) {
      setValidationError(
        requestError instanceof Error
          ? requestError.message
          : 'Website validation failed.',
      )
    } finally {
      setIsValidating(false)
    }
  }

  /* =======================================================
     ONE CLICK BUILD
     ======================================================= */

  const handleCompleteBuild = async () => {
    setBuildError('')
    setBuildResult(undefined)
    setIsBuilding(true)

    try {
      const result =
        await buildCompleteWebsite(id)

      setBuildResult(result)

      if (result.website) {
        setGeneratedWebsite(result.website)
      }

      if (result.validation) {
        setValidation(result.validation)
      }

      await Promise.all([
        loadProject(),
        loadResearch(),
        loadBlueprint(),
        loadSpecification(),
        loadGeneratedWebsite(),
      ])

      if (!result.success) {
        setBuildError(
          result.errorMessage ??
            'The website build failed.',
        )
      }
    } catch (requestError) {
      setBuildError(
        requestError instanceof Error
          ? requestError.message
          : 'The complete website build failed.',
      )
    } finally {
      setIsBuilding(false)
    }
  }

  /* =======================================================
     DELETE
     ======================================================= */

  const handleDelete = async () => {
    setDeleteError('')
    setIsDeleting(true)

    try {
      await deleteProject(id)
      onDeleted()
    } catch (requestError) {
      setDeleteError(
        requestError instanceof Error
          ? requestError.message
          : 'The project could not be deleted.',
      )

      setIsDeleting(false)
    }
  }

  /* =======================================================
     LOADING / ERROR
     ======================================================= */

  if (error) {
    return (
      <main className="mx-auto max-w-7xl px-5 py-14 sm:px-8">
        <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-rose-900">
          <h1 className="text-xl font-bold">
            Project could not be loaded
          </h1>

          <p className="mt-2 text-sm">
            {error}
          </p>

          <div className="mt-5 flex gap-3">
            <button
              type="button"
              onClick={() => void loadProject()}
              className="rounded-lg bg-rose-700 px-4 py-2 text-sm font-semibold text-white hover:bg-rose-800"
            >
              Try again
            </button>

            <button
              type="button"
              onClick={onBack}
              className="rounded-lg border border-rose-300 bg-white px-4 py-2 text-sm font-semibold"
            >
              Back to projects
            </button>
          </div>
        </div>
      </main>
    )
  }

  if (!project) {
    return (
      <main className="mx-auto max-w-7xl px-5 py-14 text-center text-slate-600 sm:px-8">
        Loading project...
      </main>
    )
  }

  /* =======================================================
     PIPELINE STATE
     ======================================================= */

  const researchCompleted =
    research?.status === 'COMPLETED'

  const blueprintCompleted =
    Boolean(blueprint)

  const specificationCompleted =
    Boolean(specification)

  const websiteCompleted =
    Boolean(generatedWebsite)

  const validationSucceeded =
    validation?.success === true ||
    buildResult?.validation?.success === true

  const buildSucceeded =
    buildResult?.success === true ||
    project.status === 'BUILD_SUCCESS'

  const anyBuildRunning =
    isBuilding ||
    isResearching ||
    isGeneratingBlueprint ||
    isGeneratingSpecification ||
    isGeneratingWebsite ||
    isExporting ||
    isValidating

  return (
    <main className="mx-auto max-w-7xl px-5 py-10 sm:px-8 sm:py-14">

      {/* =================================================
          HEADER
      ================================================= */}

      <div className="flex flex-col justify-between gap-6 lg:flex-row lg:items-start">
        <div>
          <button
            type="button"
            onClick={onBack}
            className="mb-5 text-sm font-semibold text-sky-700 hover:text-sky-900"
          >
            ← Back to projects
          </button>

          <div className="flex flex-wrap items-center gap-3">
            <h1 className="text-3xl font-black tracking-tight text-slate-950 sm:text-4xl">
              {project.companyName}
            </h1>

            <StatusBadge status={project.status} />
          </div>

          <p className="mt-2 text-sm text-slate-600">
            {project.industry} · {project.location}
          </p>
        </div>

        <div className="flex flex-wrap gap-3">
          <button
            type="button"
            onClick={onEdit}
            className="rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
          >
            Edit Project
          </button>

          <button
            type="button"
            onClick={() =>
              setShowDeleteConfirmation(true)
            }
            className="rounded-xl border border-rose-200 bg-white px-4 py-2.5 text-sm font-semibold text-rose-700 hover:bg-rose-50"
          >
            Delete
          </button>
        </div>
      </div>

      {/* =================================================
          COMPLETE BUILD HERO
      ================================================= */}

      <section className="mt-8 overflow-hidden rounded-3xl border border-slate-200 bg-slate-950 p-6 text-white shadow-xl sm:p-8">
        <div className="flex flex-col gap-6 lg:flex-row lg:items-center lg:justify-between">
          <div className="max-w-3xl">
            <p className="text-xs font-bold uppercase tracking-[0.18em] text-sky-300">
              WebForge AI
            </p>

            <h2 className="mt-2 text-2xl font-black sm:text-3xl">
              Generate the complete website
            </h2>

            <p className="mt-3 text-sm leading-6 text-slate-300">
              Automatically run research, blueprint,
              specification, website generation, export,
              build validation and repair.
            </p>
          </div>

          <button
            type="button"
            onClick={() => void handleCompleteBuild()}
            disabled={anyBuildRunning}
            className="shrink-0 rounded-2xl bg-sky-500 px-6 py-3.5 text-sm font-black text-white shadow-lg transition hover:bg-sky-400 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {isBuilding
              ? 'Building Website...'
              : buildSucceeded
                ? 'Rebuild Complete Website'
                : '🚀 Generate Complete Website'}
          </button>
        </div>

        {isBuilding && (
          <div className="mt-6 rounded-2xl border border-white/10 bg-white/5 p-4">
            <div className="flex items-center gap-3">
              <div className="h-2.5 w-2.5 animate-pulse rounded-full bg-sky-400" />

              <p className="text-sm font-semibold text-slate-200">
                WebForge is processing the complete build pipeline...
              </p>
            </div>

            <div className="mt-4 grid gap-2 text-xs text-slate-400 sm:grid-cols-3 lg:grid-cols-6">
              <span>1. Research</span>
              <span>2. Blueprint</span>
              <span>3. Specification</span>
              <span>4. Website</span>
              <span>5. Export</span>
              <span>6. Validate</span>
            </div>
          </div>
        )}

        {buildError && (
          <div className="mt-5 rounded-xl border border-rose-400/30 bg-rose-500/10 p-4 text-sm text-rose-200">
            {buildError}
          </div>
        )}

        {buildResult?.success && (
          <div className="mt-5 rounded-xl border border-emerald-400/30 bg-emerald-500/10 p-4 text-sm font-semibold text-emerald-200">
            🎉 Website build completed successfully.
          </div>
        )}
      </section>

      {/* =================================================
          PROJECT INFORMATION
      ================================================= */}

      <section className="mt-8 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-7">
        <div className="mb-6">
          <p className="text-xs font-bold uppercase tracking-[0.15em] text-sky-700">
            Project information
          </p>

          <h2 className="mt-1 text-2xl font-black text-slate-950">
            Client Requirements
          </h2>
        </div>

        <dl className="grid gap-7 md:grid-cols-2">

          <DetailBlock label="Company website">
            {project.companyWebsite ? (
              <a
                href={project.companyWebsite}
                target="_blank"
                rel="noreferrer"
                className="break-all font-medium text-sky-700 hover:underline"
              >
                {project.companyWebsite}
              </a>
            ) : (
              'Not provided'
            )}
          </DetailBlock>

          <DetailBlock label="Industry">
            {project.industry}
          </DetailBlock>

          <DetailBlock label="Location">
            {project.location}
          </DetailBlock>

          <DetailBlock label="Website goal">
            {project.websiteGoal}
          </DetailBlock>

          <DetailBlock label="Target audience">
            {project.targetAudience}
          </DetailBlock>

          <DetailBlock label="Company description">
            {project.companyDescription || 'Not provided'}
          </DetailBlock>

          <DetailBlock label="Design preferences">
            {project.designPreferences || 'Not provided'}
          </DetailBlock>

          <DetailBlock label="Required pages">
            <ValueList
              values={project.requiredPages ?? []}
            />
          </DetailBlock>

          <DetailBlock label="Required features">
            <ValueList
              values={project.requiredFeatures ?? []}
            />
          </DetailBlock>

          <DetailBlock label="Reference websites">
            <ValueList
              values={project.referenceWebsites ?? []}
              linkValues
            />
          </DetailBlock>

          <DetailBlock label="Competitor websites">
            <ValueList
              values={project.competitorWebsites ?? []}
              linkValues
            />
          </DetailBlock>

          <DetailBlock label="Created">
            {formatDateTime(project.createdAt)}
          </DetailBlock>

          <DetailBlock label="Last updated">
            {formatDateTime(project.updatedAt)}
          </DetailBlock>
        </dl>
      </section>

      {/* =================================================
          AI WORKFLOW
      ================================================= */}

      <section className="mt-8">
        <div className="mb-5">
          <p className="text-xs font-bold uppercase tracking-[0.15em] text-sky-700">
            AI website workflow
          </p>

          <h2 className="mt-1 text-2xl font-black text-slate-950">
            Research → Blueprint → Specification → Website
          </h2>

          <p className="mt-2 max-w-3xl text-sm leading-6 text-slate-600">
            Run each stage independently or use the complete
            website build button above.
          </p>
        </div>

        <div className="space-y-4">

          {/* RESEARCH */}

          <PipelineStep
            number={1}
            title="AI Research"
            description="Analyze the company, audience, market, competitors and website strategy."
            status={
              isResearching
                ? 'running'
                : researchCompleted
                  ? 'completed'
                  : 'ready'
            }
          >
            <div className="flex flex-wrap items-center gap-3">
              {research && (
                <ResearchStatusBadge
                  status={research.status}
                />
              )}

              {!researchCompleted && (
                <button
                  type="button"
                  onClick={() =>
                    void handleStartResearch()
                  }
                  disabled={
                    isResearching ||
                    anyBuildRunning
                  }
                  className="rounded-xl bg-sky-700 px-4 py-2.5 text-sm font-bold text-white hover:bg-sky-800 disabled:cursor-not-allowed disabled:opacity-60"
                >
                  {isResearching
                    ? 'Researching...'
                    : 'Start AI Research'}
                </button>
              )}
            </div>

            {researchMessage && (
              <p className="mt-3 rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-800">
                {researchMessage}
              </p>
            )}

            {researchError && (
              <p className="mt-3 rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-800">
                {researchError}
              </p>
            )}

            {researchLoadError && !research && (
              <p className="mt-3 text-sm text-amber-700">
                {researchLoadError}
              </p>
            )}
          </PipelineStep>

          {/* BLUEPRINT */}

          <PipelineStep
            number={2}
            title="Website Blueprint"
            description="Convert the research into the website architecture, design system, pages and components."
            status={
              isGeneratingBlueprint
                ? 'running'
                : blueprintCompleted
                  ? 'completed'
                  : researchCompleted
                    ? 'ready'
                    : 'locked'
            }
          >
            <div className="flex flex-wrap items-center gap-3">
              {blueprintCompleted ? (
                <span className="inline-flex rounded-full bg-emerald-100 px-3 py-1.5 text-xs font-bold uppercase tracking-wide text-emerald-800">
                  Blueprint generated
                </span>
              ) : (
                <button
                  type="button"
                  onClick={() =>
                    void handleGenerateBlueprint()
                  }
                  disabled={
                    isGeneratingBlueprint ||
                    !researchCompleted ||
                    anyBuildRunning
                  }
                  className="rounded-xl bg-slate-950 px-4 py-2.5 text-sm font-bold text-white hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {isGeneratingBlueprint
                    ? 'Generating Blueprint...'
                    : 'Generate Blueprint'}
                </button>
              )}
            </div>

            {!researchCompleted &&
              !blueprintCompleted && (
                <p className="mt-3 text-xs text-slate-500">
                  Complete AI research before generating
                  the blueprint.
                </p>
              )}

            {blueprintMessage && (
              <p className="mt-3 rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-800">
                {blueprintMessage}
              </p>
            )}

            {blueprintError && (
              <p className="mt-3 rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-800">
                {blueprintError}
              </p>
            )}

            {blueprintLoadError && !blueprint && (
              <p className="mt-3 text-sm text-slate-500">
                No blueprint is currently available.
              </p>
            )}
          </PipelineStep>

          {/* SPECIFICATION */}

          <PipelineStep
            number={3}
            title="Website Specification"
            description="Turn the blueprint into a detailed implementation specification."
            status={
              isGeneratingSpecification
                ? 'running'
                : specificationCompleted
                  ? 'completed'
                  : blueprintCompleted
                    ? 'ready'
                    : 'locked'
            }
          >
            <div className="flex flex-wrap items-center gap-3">
              {specificationCompleted ? (
                <span className="inline-flex rounded-full bg-emerald-100 px-3 py-1.5 text-xs font-bold uppercase tracking-wide text-emerald-800">
                  Specification generated
                </span>
              ) : (
                <button
                  type="button"
                  onClick={() =>
                    void handleGenerateSpecification()
                  }
                  disabled={
                    isGeneratingSpecification ||
                    !blueprintCompleted ||
                    anyBuildRunning
                  }
                  className="rounded-xl bg-violet-700 px-4 py-2.5 text-sm font-bold text-white hover:bg-violet-800 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {isGeneratingSpecification
                    ? 'Generating Specification...'
                    : 'Generate Specification'}
                </button>
              )}
            </div>

            {!blueprintCompleted &&
              !specificationCompleted && (
                <p className="mt-3 text-xs text-slate-500">
                  Complete the website blueprint first.
                </p>
              )}

            {specificationMessage && (
              <p className="mt-3 rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-800">
                {specificationMessage}
              </p>
            )}

            {specificationError && (
              <p className="mt-3 rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-800">
                {specificationError}
              </p>
            )}

            {specificationLoadError &&
              !specification && (
                <p className="mt-3 text-sm text-slate-500">
                  No website specification is currently
                  available.
                </p>
              )}
          </PipelineStep>

          {/* WEBSITE */}

          <PipelineStep
            number={4}
            title="Website Generation"
            description="Generate the complete React + TypeScript website from the specification."
            status={
              isGeneratingWebsite
                ? 'running'
                : websiteCompleted
                  ? 'completed'
                  : specificationCompleted
                    ? 'ready'
                    : 'locked'
            }
          >
            <div className="flex flex-wrap items-center gap-3">
              {websiteCompleted ? (
                <span className="inline-flex rounded-full bg-emerald-100 px-3 py-1.5 text-xs font-bold uppercase tracking-wide text-emerald-800">
                  Website generated
                </span>
              ) : (
                <button
                  type="button"
                  onClick={() =>
                    void handleGenerateWebsite()
                  }
                  disabled={
                    isGeneratingWebsite ||
                    !specificationCompleted ||
                    anyBuildRunning
                  }
                  className="rounded-xl bg-indigo-700 px-4 py-2.5 text-sm font-bold text-white hover:bg-indigo-800 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {isGeneratingWebsite
                    ? 'Generating Website...'
                    : 'Generate Website'}
                </button>
              )}

              {websiteCompleted && (
                <button
                  type="button"
                  onClick={() =>
                    void handleExportWebsite()
                  }
                  disabled={
                    isExporting ||
                    anyBuildRunning
                  }
                  className="rounded-xl bg-slate-950 px-4 py-2.5 text-sm font-bold text-white hover:bg-slate-800 disabled:opacity-50"
                >
                  {isExporting
                    ? 'Exporting...'
                    : 'Export Website'}
                </button>
              )}
            </div>

            {websiteMessage && (
              <p className="mt-3 rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-800">
                {websiteMessage}
              </p>
            )}

            {websiteError && (
              <p className="mt-3 rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-800">
                {websiteError}
              </p>
            )}

            {exportMessage && (
              <p className="mt-3 rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-800">
                {exportMessage}
              </p>
            )}

            {exportError && (
              <p className="mt-3 rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-800">
                {exportError}
              </p>
            )}

            {websiteLoadError &&
              !generatedWebsite && (
                <p className="mt-3 text-sm text-slate-500">
                  No generated website is currently
                  available.
                </p>
              )}
          </PipelineStep>

          {/* VALIDATION */}

          <PipelineStep
            number={5}
            title="Build & Validation"
            description="Build the generated website and validate that the production project compiles successfully."
            status={
              isValidating
                ? 'running'
                : validationSucceeded || buildSucceeded
                  ? 'completed'
                  : websiteCompleted
                    ? 'ready'
                    : 'locked'
            }
          >
            <div className="flex flex-wrap items-center gap-3">
              <button
                type="button"
                onClick={() =>
                  void handleValidateWebsite()
                }
                disabled={
                  isValidating ||
                  !websiteCompleted ||
                  anyBuildRunning
                }
                className="rounded-xl bg-emerald-700 px-4 py-2.5 text-sm font-bold text-white hover:bg-emerald-800 disabled:cursor-not-allowed disabled:opacity-50"
              >
                {isValidating
                  ? 'Validating...'
                  : 'Build & Validate'}
              </button>

              {validationSucceeded && (
                <span className="inline-flex rounded-full bg-emerald-100 px-3 py-1.5 text-xs font-bold uppercase tracking-wide text-emerald-800">
                  BUILD_SUCCESS
                </span>
              )}
            </div>

            {!websiteCompleted && (
              <p className="mt-3 text-xs text-slate-500">
                Generate the website before validating it.
              </p>
            )}

            {validationError && (
              <p className="mt-3 rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-800">
                {validationError}
              </p>
            )}
          </PipelineStep>
        </div>
      </section>

      {/* =================================================
          FINAL WEBSITE RESULT
      ================================================= */}

      {(buildSucceeded ||
        websiteCompleted ||
        validationSucceeded) && (
        <section className="mt-8 overflow-hidden rounded-3xl border border-emerald-200 bg-emerald-50 p-6 shadow-sm sm:p-8">
          <div className="flex flex-col gap-6 lg:flex-row lg:items-center lg:justify-between">
            <div className="max-w-3xl">
              <div className="flex flex-wrap items-center gap-3">
                <p className="text-xs font-black uppercase tracking-[0.18em] text-emerald-700">
                  Website ready
                </p>

                {buildSucceeded && (
                  <span className="rounded-full bg-emerald-200 px-3 py-1 text-xs font-black uppercase tracking-wide text-emerald-900">
                    BUILD_SUCCESS
                  </span>
                )}
              </div>

              <h2 className="mt-2 text-2xl font-black text-emerald-950">
                {buildSucceeded
                  ? 'Your website build is complete'
                  : 'Generated website available'}
              </h2>

              <p className="mt-2 max-w-2xl text-sm leading-6 text-emerald-900/70">
                Your generated website has been built and validated.
                You can now preview the generated project or export
                the generated files.
              </p>
            </div>

            <div className="flex shrink-0 flex-wrap gap-3">
              <a
                href={getWebsitePreviewUrl(id)}
                target="_blank"
                rel="noreferrer"
                className="rounded-xl bg-emerald-700 px-5 py-3 text-sm font-bold text-white shadow-sm transition hover:bg-emerald-800"
              >
                Open Preview
              </a>

              <button
                type="button"
                onClick={() => void handleExportWebsite()}
                disabled={isExporting || anyBuildRunning}
                className="rounded-xl border border-emerald-300 bg-white px-5 py-3 text-sm font-bold text-emerald-800 transition hover:bg-emerald-100 disabled:cursor-not-allowed disabled:opacity-50"
              >
                {isExporting
                  ? 'Exporting...'
                  : exportResult?.success
                    ? 'Export Again'
                    : 'Export Website'}
              </button>
            </div>
          </div>

          <div className="mt-6 rounded-2xl border border-emerald-200 bg-white p-5">
            <p className="text-xs font-black uppercase tracking-wide text-slate-500">
              Preview URL
            </p>

            <div className="mt-2 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
              <code className="break-all rounded-lg bg-slate-100 px-3 py-2 text-xs text-slate-700">
                {getWebsitePreviewUrl(id)}
              </code>

              <button
                type="button"
                onClick={() => {
                  void navigator.clipboard.writeText(
                    getWebsitePreviewUrl(id),
                  )
                }}
                className="shrink-0 rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50"
              >
                Copy Link
              </button>
            </div>
          </div>

          {exportResult?.success && (
            <div className="mt-4 grid gap-4 sm:grid-cols-2">
              <div className="rounded-xl border border-emerald-200 bg-white p-4">
                <p className="text-xs font-bold uppercase tracking-wide text-slate-500">
                  Files exported
                </p>

                <p className="mt-1 text-2xl font-black text-emerald-800">
                  {exportResult.filesExported}
                </p>
              </div>

              <div className="rounded-xl border border-emerald-200 bg-white p-4">
                <p className="text-xs font-bold uppercase tracking-wide text-slate-500">
                  Project directory
                </p>

                <p className="mt-2 break-all font-mono text-xs text-slate-700">
                  {exportResult.projectDirectory}
                </p>
              </div>
            </div>
          )}

          {exportMessage && (
            <p className="mt-4 rounded-xl border border-emerald-200 bg-emerald-100 px-4 py-3 text-sm font-semibold text-emerald-900">
              ✓ {exportMessage}
            </p>
          )}

          {exportError && (
            <p className="mt-4 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">
              {exportError}
            </p>
          )}

          {generatedWebsite?.projectDirectory && (
            <div className="mt-4 rounded-xl border border-slate-200 bg-slate-50 p-4">
              <p className="text-xs font-bold uppercase tracking-wide text-slate-500">
                Generated project
              </p>

              <p className="mt-2 break-all font-mono text-xs text-slate-700">
                {generatedWebsite.projectDirectory}
              </p>
            </div>
          )}
        </section>
      )}

      {/* =================================================
          RESEARCH RESULTS
      ================================================= */}

      {research &&
        research.status === 'COMPLETED' && (
          <section className="mt-10">
            <div className="mb-5">
              <p className="text-xs font-bold uppercase tracking-[0.15em] text-emerald-700">
                Research output
              </p>

              <h2 className="mt-1 text-2xl font-black text-slate-950">
                AI Research
              </h2>
            </div>

            <div className="grid gap-5 lg:grid-cols-2">
              <ContentSection
                title="Company overview"
                content={research.companyOverview}
              />

              <ContentSection
                title="Products and services"
                content={research.productsAndServices}
              />

              <ContentSection
                title="Target market"
                content={research.targetMarket}
              />

              <ContentSection
                title="Competitors"
                content={research.competitors}
              />

              <ContentSection
                title="Positioning"
                content={research.positioning}
              />

              <ContentSection
                title="Design insights"
                content={research.designInsights}
              />

              <div className="lg:col-span-2">
                <ContentSection
                  title="Research summary"
                  content={research.researchSummary}
                />
              </div>
            </div>
          </section>
        )}

      {/* =================================================
          BLUEPRINT RESULTS
      ================================================= */}

      {blueprint && (
        <section className="mt-10">
          <div className="mb-5">
            <p className="text-xs font-bold uppercase tracking-[0.15em] text-violet-700">
              Website planning output
            </p>

            <h2 className="mt-1 text-2xl font-black text-slate-950">
              Website Blueprint
            </h2>

            <p className="mt-2 text-sm text-slate-600">
              Generated architecture and design plan for
              this project.
            </p>
          </div>

          <div className="grid gap-5 lg:grid-cols-2">
            <ContentSection
              title="Design system"
              content={blueprint.designSystem}
            />

            <ContentSection
              title="Site architecture"
              content={blueprint.siteArchitecture}
            />

            <ContentSection
              title="Page structure"
              content={blueprint.pageStructure}
            />

            <ContentSection
              title="Components"
              content={blueprint.components}
            />

            <ContentSection
              title="Responsive strategy"
              content={blueprint.responsiveStrategy}
            />

            <ContentSection
              title="Functional requirements"
              content={blueprint.functionalRequirements}
            />

            <ContentSection
              title="Content strategy"
              content={blueprint.contentStrategy}
            />

            <ContentSection
              title="Blueprint summary"
              content={blueprint.blueprintSummary}
            />
          </div>
        </section>
      )}

      {/* =================================================
          SPECIFICATION RESULTS
      ================================================= */}

      {specification && (
        <section className="mt-10">
          <div className="mb-5">
            <p className="text-xs font-bold uppercase tracking-[0.15em] text-indigo-700">
              Website implementation output
            </p>

            <h2 className="mt-1 text-2xl font-black text-slate-950">
              Website Specification
            </h2>

            <p className="mt-2 text-sm text-slate-600">
              Detailed implementation instructions used
              to generate the website.
            </p>
          </div>

          <div className="grid gap-5 lg:grid-cols-2">
            <ContentSection
              title="Site configuration"
              content={specification.siteConfig}
            />

            <ContentSection
              title="Pages"
              content={specification.pages}
            />

            <ContentSection
              title="Components"
              content={specification.components}
            />

            <ContentSection
              title="Routes"
              content={specification.routes}
            />

            <ContentSection
              title="Content"
              content={specification.content}
            />

            <ContentSection
              title="Interactions"
              content={specification.interactions}
            />

            <ContentSection
              title="Styling"
              content={specification.styling}
            />

            <ContentSection
              title="Specification summary"
              content={specification.specificationSummary}
            />
          </div>
        </section>
      )}

      {/* =================================================
          VALIDATION OUTPUT
      ================================================= */}

      {validation && (
        <section className="mt-10">
          <ContentSection
            title="Build validation"
            content={
              validation.output ||
              validation.status ||
              'Validation completed.'
            }
          />
        </section>
      )}

      {/* =================================================
          DELETE CONFIRMATION
      ================================================= */}

      {showDeleteConfirmation && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 px-5">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <h2 className="text-xl font-bold text-slate-950">
              Delete project?
            </h2>

            <p className="mt-2 text-sm leading-6 text-slate-600">
              This will permanently delete this project
              and its associated planning data.
            </p>

            {deleteError && (
              <p className="mt-4 rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-800">
                {deleteError}
              </p>
            )}

            <div className="mt-6 flex justify-end gap-3">
              <button
                type="button"
                onClick={() =>
                  setShowDeleteConfirmation(false)
                }
                disabled={isDeleting}
                className="rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
              >
                Cancel
              </button>

              <button
                type="button"
                onClick={() => void handleDelete()}
                disabled={isDeleting}
                className="rounded-xl bg-rose-600 px-4 py-2.5 text-sm font-bold text-white hover:bg-rose-700 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {isDeleting
                  ? 'Deleting...'
                  : 'Delete project'}
              </button>
            </div>
          </div>
        </div>
      )}
    </main>
  )
}

export default ProjectDetails