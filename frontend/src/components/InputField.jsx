import { useId } from 'react';
export default function InputField({ label, error, ...props }) {
  const id = useId();
  return (
    <div className="space-y-2">
      <label htmlFor={id} className="block text-sm font-bold">
        {label}
      </label>
      <input
        id={id}
        className="min-h-12 w-full rounded-button border border-border bg-background px-4 py-3"
        aria-invalid={!!error}
        aria-describedby={error ? id + '-error' : undefined}
        {...props}
      />
      {error && (
        <p id={id + '-error'} className="text-sm text-danger-text">
          {error}
        </p>
      )}
    </div>
  );
}
