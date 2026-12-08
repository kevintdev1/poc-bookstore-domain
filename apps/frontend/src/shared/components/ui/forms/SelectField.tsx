import { forwardRef, type SelectHTMLAttributes, useId } from "react";

export interface SelectOption {
	value: string;
	label: string;
}

export interface SelectFieldProps
	extends SelectHTMLAttributes<HTMLSelectElement> {
	label?: string;
	error?: string;
	options: SelectOption[];
	placeholder?: string;
}

export const SelectField = forwardRef<HTMLSelectElement, SelectFieldProps>(
	(
		{ label, error, options, placeholder, id, className = "", ...props },
		ref,
	) => {
		const generatedId = useId();
		const selectId = id ?? generatedId;
		const errorId = `${selectId}-error`;

		return (
			<div className="flex flex-col gap-1.5">
				{label && (
					<label
						htmlFor={selectId}
						className="text-sm font-medium text-slate-700"
					>
						{label}
					</label>
				)}
				<select
					ref={ref}
					id={selectId}
					aria-invalid={Boolean(error)}
					aria-describedby={error ? errorId : undefined}
					className={`w-full rounded-md border bg-white px-3 py-2 text-sm text-slate-900 shadow-xs outline-none transition-colors focus:ring-2 ${
						error
							? "border-red-500 focus:border-red-500 focus:ring-red-200"
							: "border-slate-300 focus:border-slate-900 focus:ring-slate-200"
					} ${className}`}
					{...props}
				>
					{placeholder && (
						<option value="" disabled>
							{placeholder}
						</option>
					)}
					{options.map((option) => (
						<option key={option.value} value={option.value}>
							{option.label}
						</option>
					))}
				</select>
				{error && (
					<span id={errorId} role="alert" className="text-xs text-red-600">
						{error}
					</span>
				)}
			</div>
		);
	},
);

SelectField.displayName = "SelectField";
