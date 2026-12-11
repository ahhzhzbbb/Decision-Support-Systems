import type { InputHTMLAttributes, ReactNode, SelectHTMLAttributes } from 'react';

const CONTROL_CLASS =
  'h-9 w-full rounded-md border border-[#DADCE0] bg-white px-3 text-sm text-[#202124] focus:border-[#1A73E8] focus:outline-none disabled:bg-[#F1F3F4] disabled:text-[#5F6368]';

interface FieldWrapperProps {
  label: string;
  htmlFor?: string;
  required?: boolean;
  children: ReactNode;
}

export function FieldWrapper({ label, htmlFor, required, children }: FieldWrapperProps) {
  return (
    <div className="flex flex-col gap-1">
      <label htmlFor={htmlFor} className="text-xs font-medium text-[#5F6368]">
        {label}
        {required ? ' *' : ''}
      </label>
      {children}
    </div>
  );
}

interface TextInputProps extends InputHTMLAttributes<HTMLInputElement> {
  label: string;
}

export function TextInput({ label, id, required, className = '', ...props }: TextInputProps) {
  return (
    <FieldWrapper label={label} htmlFor={id} required={required}>
      <input id={id} required={required} className={`${CONTROL_CLASS} ${className}`} {...props} />
    </FieldWrapper>
  );
}

interface SelectOption {
  value: string;
  label: string;
}

interface SelectInputProps extends SelectHTMLAttributes<HTMLSelectElement> {
  label: string;
  options: readonly SelectOption[];
}

export function SelectInput({
  label,
  id,
  required,
  options,
  className = '',
  ...props
}: SelectInputProps) {
  return (
    <FieldWrapper label={label} htmlFor={id} required={required}>
      <select id={id} required={required} className={`${CONTROL_CLASS} ${className}`} {...props}>
        {options.map((option) => (
          <option key={option.value} value={option.value}>
            {option.label}
          </option>
        ))}
      </select>
    </FieldWrapper>
  );
}

interface CheckboxInputProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'type'> {
  label: string;
}

export function CheckboxInput({ label, id, className = '', ...props }: CheckboxInputProps) {
  return (
    <label
      htmlFor={id}
      className={`inline-flex items-center gap-2 text-sm text-[#202124] cursor-pointer select-none ${className}`}
    >
      <input
        id={id}
        type="checkbox"
        className="h-4 w-4 rounded border-[#DADCE0] accent-[#1A73E8]"
        {...props}
      />
      <span>{label}</span>
    </label>
  );
}
