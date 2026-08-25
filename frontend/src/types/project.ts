export type ProjectStatus =
  | 'DRAFT'
  | 'RESEARCH_PENDING'
  | 'RESEARCHING'
  | 'RESEARCH_COMPLETED'
  | 'DESIGN_PENDING'
  | 'DESIGN_COMPLETED'
  | 'PDF_COMPLETED'
  | 'BLUEPRINT_PENDING'
  | 'BLUEPRINT_GENERATING'
  | 'BLUEPRINT_COMPLETED'
  | 'SPECIFICATION_PENDING'
  | 'SPECIFICATION_GENERATING'
  | 'SPECIFICATION_COMPLETED'
  | 'WEBSITE_GENERATING'
  | 'WEBSITE_GENERATED'
  | 'EXPORTING'
  | 'EXPORTED'
  | 'VALIDATING'
  | 'REPAIRING'
  | 'BUILD_SUCCESS'
  | 'BUILD_FAILED'

export type ResearchStatus =
  | 'PENDING'
  | 'IN_PROGRESS'
  | 'COMPLETED'
  | 'FAILED'

export interface ProjectRequest {
  companyName: string
  companyWebsite: string
  industry: string
  location: string
  companyDescription: string
  websiteGoal: string
  targetAudience: string
  requiredPages: string[]
  requiredFeatures: string[]
  designPreferences: string
  referenceWebsites: string[]
  competitorWebsites: string[]
}

export interface Project extends ProjectRequest {
  id: number
  status: ProjectStatus
  createdAt: string
  updatedAt: string
}

export interface Research {
  id: number
  projectId: number
  status: ResearchStatus
  companyOverview: string
  productsAndServices: string
  targetMarket: string
  competitors: string
  positioning: string
  designInsights: string
  researchSummary: string
  createdAt: string
  updatedAt: string
}

export interface Blueprint {
  id: number
  projectId: number
  designSystem: string
  siteArchitecture: string
  pageStructure: string
  components: string
  responsiveStrategy: string
  functionalRequirements: string
  contentStrategy: string
  blueprintSummary: string
  createdAt: string
  updatedAt: string
}

export interface WebsiteSpecification {
  id: number
  projectId: number
  siteConfig: string
  pages: string
  components: string
  routes: string
  content: string
  interactions: string
  styling: string
  specificationSummary: string
  createdAt: string
  updatedAt: string
}

export interface GeneratedWebsite {
  id: number
  projectId: number
  status?: string
  projectDirectory?: string
  packageJson?: string
  files?: unknown[]
  generationSummary?: string
  createdAt?: string
  updatedAt?: string
}

export interface BuildValidationResult {
  success: boolean
  status: string
  output?: string
  projectDirectory?: string
}

export interface RepairResult {
  success: boolean
  status?: string
  message?: string
  output?: string
}

export interface WebsiteBuildResult {
  success: boolean
  status: string
  projectId: number
  research: Research | null
  blueprint: Blueprint | null
  specification: WebsiteSpecification | null
  website: GeneratedWebsite | null
  exportResult: string | null
  validation: BuildValidationResult | null
  repair: RepairResult | null
  errorMessage: string | null
}