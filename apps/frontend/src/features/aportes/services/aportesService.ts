import { apiClient } from "@/shared/http/apiClient";
import type {
	AporteResponse,
	RegistrarAportePayload,
} from "../types/aporte.types";

export async function registrarAporte(
	payload: RegistrarAportePayload,
): Promise<AporteResponse> {
	const response = await apiClient.post<AporteResponse>("/aportes", payload);
	return response.data;
}
