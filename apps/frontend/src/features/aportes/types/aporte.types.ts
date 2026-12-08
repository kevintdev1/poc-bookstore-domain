import type { z } from "zod";
import type { Insumo, TipoInsumo } from "@/features/insumos/types/insumo.types";
import type { Operacion } from "@/features/multas/types/multa.types";
import type { registrarAporteSchema } from "../schemas/aporte.schemas";

export type RegistrarAporteFormValues = z.infer<typeof registrarAporteSchema>;

export interface RegistrarAportePayload {
	bibliotecarioId: string;
	personaId: string;
	sedeId: string;
	codigo: string;
	titulo: string;
	tipo: TipoInsumo;
	autor: string | null;
	edicion: string | null;
	duracionMinutos: number | null;
	especificaciones: string | null;
}

export interface AporteResponse {
	insumo: Insumo;
	operacion: Operacion;
}
