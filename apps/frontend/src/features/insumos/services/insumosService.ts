import { apiClient } from "@/shared/http/apiClient";
import type { Insumo } from "../types/insumo.types";

export async function getInsumos(): Promise<Insumo[]> {
	const response = await apiClient.get<Insumo[]>("/insumos");
	return response.data;
}
