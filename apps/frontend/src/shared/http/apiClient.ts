import axios, { type AxiosError } from "axios";
import { ApiError, type ApiErrorPayload } from "./apiError";

const baseURL =
	import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080/api";

export const apiClient = axios.create({
	baseURL,
	timeout: 10_000,
	headers: {
		"Content-Type": "application/json",
		Accept: "application/json",
	},
});

apiClient.interceptors.response.use(
	(response) => response,
	(error: AxiosError<ApiErrorPayload>) => {
		const status = error.response?.status ?? 0;
		const payload = error.response?.data;

		const message =
			payload?.message ??
			payload?.error ??
			(status === 0
				? "No se pudo conectar con el servidor backend."
				: `Error HTTP ${status}`);

		return Promise.reject(
			new ApiError(message, status, payload?.rule, payload?.details),
		);
	},
);
