export interface FeedbackState {
	type: "success" | "error";
	message: string;
	rule?: string;
}

export interface FeedbackBannerProps {
	feedback: FeedbackState | null;
	onDismiss: () => void;
}

export function FeedbackBanner({ feedback, onDismiss }: FeedbackBannerProps) {
	if (!feedback) {
		return null;
	}

	const isError = feedback.type === "error";

	return (
		<div
			role={isError ? "alert" : "status"}
			className={`flex items-start justify-between gap-4 rounded-lg border px-4 py-3 text-sm ${
				isError
					? "border-red-200 bg-red-50 text-red-900"
					: "border-emerald-200 bg-emerald-50 text-emerald-900"
			}`}
		>
			<div className="space-y-0.5">
				{feedback.rule && (
					<p className="font-semibold">Regla {feedback.rule}</p>
				)}
				<p>{feedback.message}</p>
			</div>
			<button
				type="button"
				onClick={onDismiss}
				className="shrink-0 rounded px-2 py-0.5 text-xs font-medium hover:bg-black/5"
			>
				Cerrar
			</button>
		</div>
	);
}
