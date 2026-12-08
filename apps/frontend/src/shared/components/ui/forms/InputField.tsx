import { forwardRef, type InputHTMLAttributes, useId } from "react";

export interface InputFieldProps extends InputHTMLAttributes<HTMLInputElement> {
	label?: string;
	error?: string;
}

export const InputField = forwardRef<HTMLInputElement, InputFieldProps>(
	({ label, error, id, className = "", ...props }, ref) => {
		const generatedId = useId();
		const inputId = id ?? generatedId;
		const errorId = `${inputId}-error`;

		return (
			<div className="flex flex-col gap-1.5">
				{label && (
					<label
						htmlFor={inputId}
						className="text-sm font-medium text-slate-700"
					>
						{label}
					</label>
				)}
				<input
					ref={ref}
					id={inputId}
					aria-invalid={Boolean(error)}
					aria-describedby={error ? errorId : undefined}
					className={`w-full rounded-md border bg-white px-3 py-2 text-sm text-slate-900 shadow-xs outline-none transition-colors placeholder:text-slate-400 focus:ring-2 ${
						error
							? "border-red-500 focus:border-red-500 focus:ring-red-200"
							: "border-slate-300 focus:border-slate-900 focus:ring-slate-200"
					} ${className}`}
					{...props}
				/>
				{error && (
					<span id={errorId} role="alert" className="text-xs text-red-600">
						{error}
					</span>
				)}
			</div>
		);
	},
);

InputField.displayName = "InputField";
