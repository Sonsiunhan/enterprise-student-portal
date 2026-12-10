import type {
  InputHTMLAttributes,
  SelectHTMLAttributes,
  TextareaHTMLAttributes,
} from "react";

interface BaseFieldProps {
  label: string;
  required?: boolean;
  tooltip?: string;
  error?: string;
}

const inputBaseClass =
  "h-9 w-full rounded-lg border bg-surface px-3 text-sm text-foreground transition-colors placeholder:text-muted/60 focus:outline-none focus:ring-2";

function FieldLabel({
  id,
  label,
  required,
  tooltip,
}: {
  id?: string;
  label: string;
  required?: boolean;
  tooltip?: string;
}) {
  return (
    <div className="flex items-center gap-1.5">
      <label htmlFor={id} className="text-sm font-medium text-foreground">
        {label}
        {required && <span className="ml-0.5 text-red-500">*</span>}
      </label>
      {tooltip && (
        <span
          title={tooltip}
          className="inline-flex h-4 w-4 cursor-help items-center justify-center rounded-full bg-surface-muted text-[10px] font-semibold text-muted"
        >
          ?
        </span>
      )}
    </div>
  );
}

export function InputField({
  label,
  required,
  tooltip,
  error,
  id,
  className = "",
  ...props
}: BaseFieldProps & InputHTMLAttributes<HTMLInputElement>) {
  const borderClass = error
    ? "border-red-400 focus:border-red-500 focus:ring-red-100"
    : "border-border focus:border-primary focus:ring-primary/12";

  return (
    <div className="flex flex-col gap-1.5">
      <FieldLabel id={id} label={label} required={required} tooltip={tooltip} />
      <input
        id={id}
        className={`${inputBaseClass} ${borderClass} ${className}`}
        {...props}
      />
      {error && <p className="text-xs text-red-600">{error}</p>}
    </div>
  );
}

export function SelectField({
  label,
  required,
  tooltip,
  error,
  id,
  children,
  className = "",
  ...props
}: BaseFieldProps & SelectHTMLAttributes<HTMLSelectElement>) {
  const borderClass = error
    ? "border-red-400 focus:border-red-500 focus:ring-red-100"
    : "border-border focus:border-primary focus:ring-primary/12";

  return (
    <div className="flex flex-col gap-1.5">
      <FieldLabel id={id} label={label} required={required} tooltip={tooltip} />
      <select
        id={id}
        className={`${inputBaseClass} ${borderClass} ${className}`}
        {...props}
      >
        {children}
      </select>
      {error && <p className="text-xs text-red-600">{error}</p>}
    </div>
  );
}

export function TextareaField({
  label,
  required,
  tooltip,
  error,
  id,
  rows = 3,
  className = "",
  ...props
}: BaseFieldProps & TextareaHTMLAttributes<HTMLTextAreaElement>) {
  const borderClass = error
    ? "border-red-400 focus:border-red-500 focus:ring-red-100"
    : "border-border focus:border-primary focus:ring-primary/12";

  return (
    <div className="flex flex-col gap-1.5">
      <FieldLabel id={id} label={label} required={required} tooltip={tooltip} />
      <textarea
        id={id}
        rows={rows}
        className={`w-full rounded-lg border bg-surface px-3 py-2 text-sm text-foreground transition-colors placeholder:text-muted/60 focus:ring-2 focus:outline-none ${borderClass} ${className}`}
        {...props}
      />
      {error && <p className="text-xs text-red-600">{error}</p>}
    </div>
  );
}
