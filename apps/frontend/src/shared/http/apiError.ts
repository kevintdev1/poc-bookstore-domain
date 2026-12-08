export interface ApiErrorPayload {
	message?: string;
	error?: string;
	rule?: string;
	details?: Record<string, string>;
}

export class ApiError extends Error {
	readonly status: number;
	readonly rule?: string;
	readonly details?: Record<string, string>;

	constructor(
		message: string,
		status: number,
		rule?: string,
		details?: Record<string, string>,
	) {
		super(message);
		this.name = "ApiError";
		this.status = status;
		this.rule = rule;
		this.details = details;
	}
}

export function extractApiErrorMessage(error: unknown): string {
	if (error instanceof ApiError) {
		return error.message;
	}
	if (error instanceof Error) {
		return error.message;
	}
	return "Ocurrió un error inesperado al comunicarse con el servidor.";
}
