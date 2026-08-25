import type { ProjectStatus } from '../types/project'

const statusStyles: Record<ProjectStatus, string> = {
  DRAFT: 'bg-slate-100 text-slate-700 ring-slate-200',

  RESEARCH_PENDING:
    'bg-amber-50 text-amber-800 ring-amber-200',

  RESEARCHING:
    'bg-sky-50 text-sky-800 ring-sky-200',

  RESEARCH_COMPLETED:
    'bg-emerald-50 text-emerald-800 ring-emerald-200',

  DESIGN_PENDING:
    'bg-violet-50 text-violet-800 ring-violet-200',

  DESIGN_COMPLETED:
    'bg-indigo-50 text-indigo-800 ring-indigo-200',

  PDF_COMPLETED:
    'bg-teal-50 text-teal-800 ring-teal-200',

  BLUEPRINT_PENDING:
    'bg-amber-50 text-amber-800 ring-amber-200',

  BLUEPRINT_GENERATING:
    'bg-sky-50 text-sky-800 ring-sky-200',

  BLUEPRINT_COMPLETED:
    'bg-emerald-50 text-emerald-800 ring-emerald-200',

  SPECIFICATION_PENDING:
    'bg-amber-50 text-amber-800 ring-amber-200',

  SPECIFICATION_GENERATING:
    'bg-sky-50 text-sky-800 ring-sky-200',

  SPECIFICATION_COMPLETED:
    'bg-emerald-50 text-emerald-800 ring-emerald-200',

  WEBSITE_GENERATING:
    'bg-blue-50 text-blue-800 ring-blue-200',

  WEBSITE_GENERATED:
    'bg-indigo-50 text-indigo-800 ring-indigo-200',

  EXPORTING:
    'bg-violet-50 text-violet-800 ring-violet-200',

  EXPORTED:
    'bg-teal-50 text-teal-800 ring-teal-200',

  VALIDATING:
    'bg-sky-50 text-sky-800 ring-sky-200',

  REPAIRING:
    'bg-orange-50 text-orange-800 ring-orange-200',

  BUILD_SUCCESS:
    'bg-emerald-50 text-emerald-800 ring-emerald-200',

  BUILD_FAILED:
    'bg-rose-50 text-rose-800 ring-rose-200',
}

function StatusBadge({
  status,
}: {
  status: ProjectStatus
}) {
  const style =
    statusStyles[status] ??
    'bg-slate-100 text-slate-700 ring-slate-200'

  return (
    <span
      className={`inline-flex rounded-full px-2.5 py-1 text-xs font-bold tracking-wide ring-1 ring-inset ${style}`}
    >
      {status.replace(/_/g, ' ')}
    </span>
  )
}

export default StatusBadge