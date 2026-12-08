import { z } from "zod";
import { nonEmptyString } from "@/shared/validations/common";

export const registrarPrestamoSchema = z.object({
	personaId: nonEmptyString("La persona"),
	insumoCodigo: nonEmptyString("El insumo"),
	fechaPrestamo: z.string().optional(),
});

export const registrarDevolucionSchema = z.object({
	insumoCodigo: nonEmptyString("El insumo"),
	fechaDevolucion: z.string().optional(),
});
