import { useState, type KeyboardEvent } from 'react'

interface TagInputProps {
  values: string[]
  onChange: (values: string[]) => void
  placeholder: string
  addLabel: string
}

function TagInput({ values, onChange, placeholder, addLabel }: TagInputProps) {
  const [value, setValue] = useState('')

  const addValue = () => {
    const nextValue = value.trim()
    if (!nextValue) return

    const alreadyExists = values.some((item) => item.toLowerCase() === nextValue.toLowerCase())
    if (!alreadyExists) {
      onChange([...values, nextValue])
    }
    setValue('')
  }

  const handleKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'Enter' || event.key === ',') {
      event.preventDefault()
      addValue()
    }
  }

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-3 transition focus-within:border-sky-500 focus-within:ring-4 focus-within:ring-sky-100">
      {values.length > 0 && (
        <div className="mb-3 flex flex-wrap gap-2">
          {values.map((item) => (
            <span key={item} className="inline-flex items-center gap-1.5 rounded-lg bg-sky-50 px-2.5 py-1 text-sm font-medium text-sky-800">
              {item}
              <button
                type="button"
                onClick={() => onChange(values.filter((valueToKeep) => valueToKeep !== item))}
                className="rounded text-sky-600 hover:text-sky-950 focus:outline-none focus:ring-2 focus:ring-sky-400"
                aria-label={`Remove ${item}`}
              >
                ×
              </button>
            </span>
          ))}
        </div>
      )}
      <div className="flex gap-2">
        <input
          value={value}
          onChange={(event) => setValue(event.target.value)}
          onKeyDown={handleKeyDown}
          onBlur={addValue}
          placeholder={placeholder}
          className="min-w-0 flex-1 border-0 bg-transparent px-1 py-1.5 text-sm text-slate-900 outline-none placeholder:text-slate-400"
        />
        <button type="button" onClick={addValue} className="shrink-0 rounded-lg bg-slate-100 px-3 py-1.5 text-sm font-semibold text-slate-700 hover:bg-slate-200">
          + {addLabel}
        </button>
      </div>
    </div>
  )
}

export default TagInput
