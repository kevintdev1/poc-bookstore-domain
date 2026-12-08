export type BadgeTone = "neutral" | "success" | "warning" | "danger";

export interface StatusBadgeProps {
	label: string;
	tone?: BadgeTone;
}

const toneClasses: Record<BadgeTone, string> = {
	neutral: "bg-slate-100 text-slate-700 ring-slate-200",
	success: "bg-emerald-50 text-emerald-800 ring-emerald-200",
	warning: "bg-amber-50 text-amber-800 ring-amber-200",
	danger: "bg-red-50 text-red-800 ring-red-200",
};

export function StatusBadge({ label, tone = "neutral" }: StatusBadgeProps) {
	return (
		<span
			className={`inline-flex items-center rounded-md px-2 py-0.5 text-xs font-medium ring-1 ring-inset ${toneClasses[tone]}`}
		>
			{label}
		</span>
	);
}
