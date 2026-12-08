import React, { useState } from 'react'

interface AttachedFile {
  id: string
  filename: string
  base64Data: string
  size: number
}

interface Props {
  onFilesChange: (files: AttachedFile[]) => void
}

const MAX_SIZE_MB = 10

export function FileUpload({ onFilesChange }: Readonly<Props>) {
  const [files, setFiles] = useState<AttachedFile[]>([])
  const [error, setError] = useState<string | null>(null)

  const handleDrop = async (e: React.DragEvent<HTMLLabelElement>) => {
      e.preventDefault()
      await processFiles(Array.from(e.dataTransfer.files))
  }

  const handleInput = async (e: React.ChangeEvent<HTMLInputElement>) => {
      if (e.target.files) {
        await processFiles(Array.from(e.target.files))
        e.target.value = ''
      }
  }

  const processFiles = async (incoming: File[]) => {
    setError(null)
    const oversized = incoming.filter(file => file.size > MAX_SIZE_MB * 1024 * 1024)
    if (oversized.length > 0) {
      setError(`Filer över ${MAX_SIZE_MB} MB stöds inte ännu: ${oversized.map(file => file.name).join(', ')}`)
      return
    }

    const converted = await Promise.all(incoming.map(async file => ({
      id: crypto.randomUUID(),
      filename: file.name,
      base64Data: await toBase64(file),
      size: file.size
    })))

    const updated = [...files, ...converted]
    setFiles(updated)
    onFilesChange(updated)
  }

  const remove = (id: string) => {
    const updated = files.filter((file) => id !== file.id)
    setFiles(updated)
    onFilesChange(updated)
  }

  return (
    <div className="space-y-3">
      <label
          htmlFor="file-input"
          onDrop={handleDrop}
          onDragOver={e => e.preventDefault()}
          className="block border-2 border-dashed border-gray-300 rounded-lg p-6 text-center
             hover:border-blue-400 focus-within:border-blue-400 transition-colors cursor-pointer"
      >
        <span className="block text-sm text-gray-500">
          Dra och släpp filer här, eller klicka för att välja
        </span>
        <span className="block text-xs text-gray-400 mt-1">Max {MAX_SIZE_MB} MB per fil</span>
        <input
            id="file-input"
            type="file"
            multiple
            className="sr-only"
            onChange={handleInput}
        />
      </label>

      {error && <p className="text-xs text-red-600">{error}</p>}

      {files.length > 0 && (
        <ul className="space-y-1">
          {files.map((file) => (
            <li key={file.id} className="flex items-center justify-between bg-gray-50 px-3 py-2 rounded text-sm">
              <span className="truncate">{file.filename}</span>
              <span className="text-gray-400 text-xs mr-2">{(file.size / 1024).toFixed(0)} KB</span>
              <button
                type="button"
                onClick={() => remove(file.id)}
                className="text-red-400 hover:text-red-600 text-xs"
              >
                Ta bort
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

function toBase64(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => {
      const result = reader.result as string
      resolve(result.split(',')[1])  // Ta bort "data:...;base64," prefix
    }
    reader.onerror = reject
    reader.readAsDataURL(file)
  })
}
