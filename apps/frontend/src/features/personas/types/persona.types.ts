export type TipoPersona =
	| "ESTUDIANTE"
	| "PROFESOR"
	| "INVESTIGADOR"
	| "EXTERNO"
	| "BIBLIOTECARIO";

export interface Persona {
	id: string;
	nombre: string;
	sedeId: string;
	tipo: TipoPersona;
	sancionada: boolean;
	prestamosActivos: string[];
}
