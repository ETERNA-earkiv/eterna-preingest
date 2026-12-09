import React from 'react'
import { UseFormRegister, FieldErrors } from 'react-hook-form'
import { RecordGroup, SchemaField } from '../api/ingestApi'

interface Props {
  recordGroup: RecordGroup
  register: UseFormRegister<any>
  errors: FieldErrors
  prefix?: string
}

export function DynamicForm({ recordGroup, register, errors, prefix = 'fieldsMap' }: Readonly<Props>) {
  return (
    <div className="space-y-4">
      {Object.entries(recordGroup).map(([index, typeConfig]) => (
          <div key={index}>
            <h3>{typeConfig.label.sv}</h3>
            {Object.entries(typeConfig.schema.properties).map(([name, field]) => (
                <FieldInput
                    key={typeConfig.metadataType + '.' + name}
                    name={name}
                    field={field}
                    required={typeConfig.schema.required?.includes(name) ?? false}
                    register={register}
                    error={(errors as any)?.[prefix]?.[typeConfig.metadataType]?.[name]}
                    prefix={prefix + '.' + typeConfig.metadataType}
                />
            ))}
          </div>
      ))}
    </div>
  )
}

const NUMERIC_TYPES = new Set(['integer', 'number'])

const isNumeric = (field: SchemaField) => NUMERIC_TYPES.has(field.type as string)

function getInputType(field: SchemaField): string {
  if (field.format === 'date') return 'date'
  if (field.format === 'date-time') return 'datetime-local'
  if (isNumeric(field)) return 'number'
  return 'text'
}

function getInputClass(hasError: boolean): string {
  const borderColor = hasError ? 'border-red-500' : 'border-gray-300'
  return `mt-1 block w-full rounded border px-3 py-2 text-sm ${borderColor} focus:outline-none focus:ring-2 focus:ring-blue-500`
}

type ControlProps = {
  field: SchemaField
  fieldPath: string
  label: string
  required: boolean
  register: UseFormRegister<any>
  className: string
}

function FieldControl({ field, fieldPath, label, required, register, className }: Readonly<ControlProps>) {
  const requiredRule = required && `${label} är obligatoriskt`

  if (field.enum) {
    return (
        <select {...register(fieldPath, { required: requiredRule })} className={className}>
          <option value="">— välj —</option>
          {field.enum.map(v => (
              <option key={v} value={v}>{v}</option>
          ))}
        </select>
    )
  }

  if (field.type === 'boolean') {
    return (
        <input
            type="checkbox"
            {...register(fieldPath)}
            className="mt-1 h-4 w-4 rounded border-gray-300"
        />
    )
  }

  return (
      <input
          type={getInputType(field)}
          {...register(fieldPath, { required: requiredRule, valueAsNumber: isNumeric(field) })}
          className={className}
          placeholder={label}
      />
  )
}

function FieldInput({
  name, field, required, register, error, prefix
}: Readonly<{
  name: string
  field: SchemaField
  required: boolean
  register: UseFormRegister<any>
  error: any
  prefix: string
}>) {
  const label = field.title ?? name

  return (
    <div>
      <label className="block text-sm font-medium text-gray-700">
        {label}{required && <span className="text-red-500 ml-1">*</span>}
      </label>

        <FieldControl
            field={field}
            fieldPath={`${prefix}.${name}`}
            label={label}
            required={required}
            register={register}
            className={getInputClass(!!error)}
        />

      {error && (
        <p className="mt-1 text-xs text-red-600">{error.message as string}</p>
      )}
    </div>
  )
}