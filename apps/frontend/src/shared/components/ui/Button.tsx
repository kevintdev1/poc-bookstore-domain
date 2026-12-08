import type { ButtonHTMLAttributes } from "react";

type ButtonVariant = "primary" | "secondary" | "danger";

export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
	variant?: ButtonVariant;
}

const variantClasses: Record<ButtonVariant, string> = {
	primary:
		"bg-[#1B5E42] text-white hover:bg-[#144A34] focus-visible:outline-[#1B5E42]",
	secondary:
		"bg-white text-[#15221B] ring-1 ring-inset ring-slate-300 hover:bg-slate-50 focus-visible:outline-slate-600",
	danger:
		"bg-red-700 text-white hover:bg-red-800 focus-visible:outline-red-700",
};

export function Button({
	variant = "primary",
	className = "",
	type = "button",
	...props
}: ButtonProps) {
	return (
		<button
			type={type}
			className={`inline-flex cursor-pointer items-center justify-center rounded-md px-4 py-2 text-sm font-medium transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 disabled:cursor-not-allowed disabled:opacity-50 ${variantClasses[variant]} ${className}`}
			{...props}
		/>
	);
}
