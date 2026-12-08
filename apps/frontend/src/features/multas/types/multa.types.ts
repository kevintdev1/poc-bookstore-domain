export type EstadoMulta = "PENDIENTE" | "PAGADA";

export interface Multa {
	id: string;
	personaId: string;
	prestamoId: string;
	insumoCodigo: string;
	unidadesRetraso: number;
	unidadTiempo: "DIAS" | "HORAS";
	monto: number;
	estado: EstadoMulta;
	fechaGeneracion: string;
	fechaPago: string | null;
}

export interface PagarMultaResponse {
	multa: Multa;
	personaSancionada: boolean;
	multasPendientesRestantes: number;
}

export interface Operacion {
	id: string;
	tipo: "PRESTAMO" | "DEVOLUCION" | "MULTA" | "APORTE";
	fecha: string;
	bibliotecarioId: string;
	personaId: string;
	insumoCodigo: string;
	sedeId: string;
	detalle: string;
}
