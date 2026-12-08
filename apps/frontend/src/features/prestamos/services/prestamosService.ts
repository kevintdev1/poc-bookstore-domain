import { apiClient } from "@/shared/http/apiClient";
import type { DevolucionResponse, Prestamo } from "../types/prestamo.types";

export interface RegistrarPrestamoPayload {
	bibliotecarioId: string;
	personaId: string;
	insumoCodigo: string;
	fechaPrestamo?: string;
}

export interface RegistrarDevolucionPayload {
	bibliotecarioId: string;
	insumoCodigo: string;
	fechaDevolucion?: string;
}

export async function getPrestamos(): Promise<Prestamo[]> {
	const response = await apiClient.get<Prestamo[]>("/prestamos");
	return response.data;
}

export async function registrarPrestamo(
	payload: RegistrarPrestamoPayload,
): Promise<Prestamo> {
	const response = await apiClient.post<Prestamo>("/prestamos", payload);
	return response.data;
}

export async function registrarDevolucion(
	payload: RegistrarDevolucionPayload,
): Promise<DevolucionResponse> {
	const response = await apiClient.post<DevolucionResponse>(
		"/prestamos/devolucion",
		payload,
	);
	return response.data;
}
