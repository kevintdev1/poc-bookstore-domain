import { apiClient } from "@/shared/http/apiClient";
import type { Persona } from "../types/persona.types";

export async function getPersonas(): Promise<Persona[]> {
	const response = await apiClient.get<Persona[]>("/personas");
	return response.data;
}
