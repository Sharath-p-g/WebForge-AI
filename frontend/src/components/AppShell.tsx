import type { ReactNode } from 'react'

interface AppShellProps {
  children: ReactNode
  onNavigate: (path: string) => void
}

function AppShell({ children, onNavigate }: AppShellProps) {
  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-7xl flex-col gap-4 px-5 py-4 sm:flex-row sm:items-center sm:justify-between sm:px-8">
          <button type="button" onClick={() => onNavigate('/')} className="flex w-fit items-center gap-3 text-left">
            <span className="grid h-9 w-9 place-items-center rounded-xl bg-slate-950 text-xs font-black tracking-tight text-white">WF</span>
            <span>
              <span className="block text-base font-bold tracking-tight">WebForge AI</span>
              <span className="block text-xs text-slate-500">Client project workspace</span>
            </span>
          </button>
          <button type="button" onClick={() => onNavigate('/projects/new')} className="rounded-lg bg-sky-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-sky-700 focus:outline-none focus:ring-4 focus:ring-sky-200">
            + Create New Project
          </button>
        </div>
      </header>
      {children}
    </div>
  )
}

export default AppShell
