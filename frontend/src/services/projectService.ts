import type {
  Project,
  ProjectRequest,
  Research,
  Blueprint,
  WebsiteSpecification,
  GeneratedWebsite,
  BuildValidationResult,
  WebsiteBuildResult,
} from '../types/project'

const apiBaseUrl =
  import.meta.env.VITE_API_BASE_URL ??
  'http://localhost:8080/api'

interface ApiErrorResponse {
  message?: string
  errorMessage?: string
}

export interface ResearchRequestResponse {
  message: string
  projectId: number
}

export interface BlueprintRequestResponse {
  message: string
  projectId: number
}

export interface WebsiteExportResponse {
  success: boolean
  projectId: number
  filesExported: number
  projectDirectory: string
  previewUrl: string
}

async function request<T>(
  path: string,
  options?: RequestInit,
): Promise<T> {
  let response: Response

  try {
    response = await fetch(`${apiBaseUrl}${path}`, {
      ...options,
      headers: {
        ...(options?.body
          ? { 'Content-Type': 'application/json' }
          : {}),
        ...options?.headers,
      },
    })
  } catch {
    throw new Error(
      'Unable to reach the WebForge AI API. Confirm that the backend is running.',
    )
  }

  const text = await response.text()

  let data: unknown = undefined

  if (text) {
    try {
      data = JSON.parse(text)
    } catch {
      data = text
    }
  }

  if (!response.ok) {
    const error = data as ApiErrorResponse | undefined

    throw new Error(
      error?.message ??
        error?.errorMessage ??
        `Request failed with HTTP ${response.status}.`,
    )
  }

  if (response.status === 204) {
    return undefined as T
  }

  return data as T
}

/* =========================================================
   PROJECTS
   ========================================================= */

export function createProject(
  project: ProjectRequest,
): Promise<Project> {
  return request<Project>('/projects', {
    method: 'POST',
    body: JSON.stringify(project),
  })
}

export function getProjects(): Promise<Project[]> {
  return request<Project[]>('/projects')
}

export function getProject(id: number): Promise<Project> {
  return request<Project>(`/projects/${id}`)
}

export function updateProject(
  id: number,
  project: ProjectRequest,
): Promise<Project> {
  return request<Project>(`/projects/${id}`, {
    method: 'PUT',
    body: JSON.stringify(project),
  })
}

export function deleteProject(id: number): Promise<void> {
  return request<void>(`/projects/${id}`, {
    method: 'DELETE',
  })
}

/* =========================================================
   RESEARCH
   ========================================================= */

export function startResearch(
  id: number,
): Promise<ResearchRequestResponse> {
  return request<ResearchRequestResponse>(
    `/projects/${id}/research`,
    {
      method: 'POST',
    },
  )
}

export function getResearch(
  id: number,
): Promise<Research> {
  return request<Research>(
    `/projects/${id}/research`,
  )
}

/* =========================================================
   BLUEPRINT
   ========================================================= */

export function generateBlueprint(
  id: number,
): Promise<BlueprintRequestResponse> {
  return request<BlueprintRequestResponse>(
    `/projects/${id}/blueprint`,
    {
      method: 'POST',
    },
  )
}

export function getBlueprint(
  id: number,
): Promise<Blueprint> {
  return request<Blueprint>(
    `/projects/${id}/blueprint`,
  )
}

/* =========================================================
   WEBSITE SPECIFICATION
   ========================================================= */

export function generateWebsiteSpecification(
  id: number,
): Promise<WebsiteSpecification> {
  return request<WebsiteSpecification>(
    `/projects/${id}/website-specification`,
    {
      method: 'POST',
    },
  )
}

export function getWebsiteSpecification(
  id: number,
): Promise<WebsiteSpecification> {
  return request<WebsiteSpecification>(
    `/projects/${id}/website-specification`,
  )
}

/* =========================================================
   WEBSITE GENERATION
   ========================================================= */

export function generateWebsite(
  id: number,
): Promise<GeneratedWebsite> {
  return request<GeneratedWebsite>(
    `/projects/${id}/generate-website`,
    {
      method: 'POST',
    },
  )
}

export function getGeneratedWebsite(
  id: number,
): Promise<GeneratedWebsite> {
  return request<GeneratedWebsite>(
    `/projects/${id}/generated-website`,
  )
}

/* =========================================================
   EXPORT
   ========================================================= */

export function exportWebsite(
  id: number,
): Promise<WebsiteExportResponse> {
  return request<WebsiteExportResponse>(
    `/projects/${id}/generated-website/export`,
    {
      method: 'POST',
    },
  )
}

/* =========================================================
   PREVIEW
   ========================================================= */

export function getWebsitePreviewUrl(
  id: number,
): string {
  return `${apiBaseUrl}/projects/${id}/preview/`
}

/* =========================================================
   VALIDATION
   ========================================================= */

export function validateWebsite(
  id: number,
): Promise<BuildValidationResult> {
  return request<BuildValidationResult>(
    `/projects/${id}/validate-website`,
    {
      method: 'POST',
    },
  )
}

/* =========================================================
   ONE-CLICK COMPLETE BUILD
   ========================================================= */

export function buildCompleteWebsite(
  id: number,
): Promise<WebsiteBuildResult> {
  return request<WebsiteBuildResult>(
    `/projects/${id}/build`,
    {
      method: 'POST',
    },
  )
}