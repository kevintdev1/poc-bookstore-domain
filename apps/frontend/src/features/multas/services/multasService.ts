import { apiClient } from "@/shared/http/apiClient";
import type {
	Multa,
	Operacion,
	PagarMultaResponse,
} from "../types/multa.types";

export async function getMultas(): Promise<Multa[]> {
	const response = await apiClient.get<Multa[]>("/multas");
	return response.data;
}

export async function pagarMulta(
	multaId: string,
	bibliotecarioId: string,
): Promise<PagarMultaResponse> {
	const response = await apiClient.post<PagarMultaResponse>(
		`/multas/${multaId}/pagar`,
		{ bibliotecarioId },
	);
	return response.data;
}

export async function getOperaciones(): Promise<Operacion[]> {
	const response = await apiClient.get<Operacion[]>("/operaciones");
	return response.data;
}

export async function resetDatosSemilla(): Promise<void> {
	await apiClient.post("/reset");
}
