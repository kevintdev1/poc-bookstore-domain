export type TipoInsumo = "LIBRO" | "REVISTA" | "DVD" | "COMPUTADORA";
export type EstadoInsumo = "DISPONIBLE" | "PRESTADO";

export interface Insumo {
	codigo: string;
	titulo: string;
	sedeId: string;
	estado: EstadoInsumo;
	tipo: TipoInsumo;
	autor: string | null;
	edicion: string | null;
	duracionMinutos: number | null;
	especificaciones: string | null;
}
