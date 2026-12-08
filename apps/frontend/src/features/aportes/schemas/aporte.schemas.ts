import { z } from "zod";
import { nonEmptyString } from "@/shared/validations/common";

export const registrarAporteSchema = z
	.object({
		personaId: nonEmptyString("La persona aportante"),
		sedeId: nonEmptyString("La sede destino"),
		codigo: nonEmptyString("El código del insumo"),
		titulo: nonEmptyString("El título"),
		tipo: z.enum(["LIBRO", "REVISTA", "DVD", "COMPUTADORA"]),
		autor: z.string().optional(),
		edicion: z.string().optional(),
		duracionMinutos: z.string().optional(),
		especificaciones: z.string().optional(),
	})
	.superRefine((data, ctx) => {
		if (data.tipo === "LIBRO" && !data.autor?.trim()) {
			ctx.addIssue({
				code: "custom",
				path: ["autor"],
				message: "El autor es obligatorio para un libro.",
			});
		}
		if (data.tipo === "REVISTA" && !data.edicion?.trim()) {
			ctx.addIssue({
				code: "custom",
				path: ["edicion"],
				message: "La edición es obligatoria para una revista.",
			});
		}
		if (data.tipo === "DVD") {
			const duracion = Number(data.duracionMinutos);
			if (
				!data.duracionMinutos?.trim() ||
				Number.isNaN(duracion) ||
				duracion <= 0
			) {
				ctx.addIssue({
					code: "custom",
					path: ["duracionMinutos"],
					message: "La duración en minutos debe ser un número mayor a 0.",
				});
			}
		}
		if (data.tipo === "COMPUTADORA" && !data.especificaciones?.trim()) {
			ctx.addIssue({
				code: "custom",
				path: ["especificaciones"],
				message: "Las especificaciones son obligatorias para una computadora.",
			});
		}
	});
