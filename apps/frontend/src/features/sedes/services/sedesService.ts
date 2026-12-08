import { apiClient } from "@/shared/http/apiClient";
import type { Sede } from "../types/sede.types";

export async function getSedes(): Promise<Sede[]> {
	const response = await apiClient.get<Sede[]>("/sedes");
	return response.data;
}
