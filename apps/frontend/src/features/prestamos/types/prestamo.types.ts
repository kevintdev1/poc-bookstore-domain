import type { z } from "zod";
import type { Insumo } from "@/features/insumos/types/insumo.types";
import type { Multa } from "@/features/multas/types/multa.types";
import type {
	registrarDevolucionSchema,
	registrarPrestamoSchema,
} from "../schemas/prestamo.schemas";

export type EstadoPrestamo = "ACTIVO" | "DEVUELTO";

export interface Prestamo {
	id: string;
	personaId: string;
	insumoCodigo: string;
	bibliotecarioId: string;
	fechaPrestamo: string;
	fechaLimite: string;
	fechaDevolucion: string | null;
	estado: EstadoPrestamo;
	retrasado?: boolean;
}

export interface DevolucionResponse {
	prestamo: Prestamo;
	insumo: Insumo;
	multaGenerada: Multa | null;
	personaSancionada: boolean;
}

export type RegistrarPrestamoFormValues = z.infer<
	typeof registrarPrestamoSchema
>;
export type RegistrarDevolucionFormValues = z.infer<
	typeof registrarDevolucionSchema
>;
