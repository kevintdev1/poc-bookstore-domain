import { useCallback, useEffect, useState } from "react";
import { getInsumos } from "@/features/insumos/services/insumosService";
import type { Insumo } from "@/features/insumos/types/insumo.types";
import {
	getMultas,
	getOperaciones,
	resetDatosSemilla,
} from "@/features/multas/services/multasService";
import type { Multa, Operacion } from "@/features/multas/types/multa.types";
import { getPersonas } from "@/features/personas/services/personasService";
import type { Persona } from "@/features/personas/types/persona.types";
import { getPrestamos } from "@/features/prestamos/services/prestamosService";
import type { Prestamo } from "@/features/prestamos/types/prestamo.types";
import { getSedes } from "@/features/sedes/services/sedesService";
import type { Sede } from "@/features/sedes/types/sede.types";
import { extractApiErrorMessage } from "@/shared/http/apiError";

export function useBibliotecaData() {
	const [sedes, setSedes] = useState<Sede[]>([]);
	const [personas, setPersonas] = useState<Persona[]>([]);
	const [insumos, setInsumos] = useState<Insumo[]>([]);
	const [prestamos, setPrestamos] = useState<Prestamo[]>([]);
	const [multas, setMultas] = useState<Multa[]>([]);
	const [operaciones, setOperaciones] = useState<Operacion[]>([]);
	const [loading, setLoading] = useState(true);
	const [loadError, setLoadError] = useState<string | null>(null);

	const reloadAll = useCallback(async () => {
		try {
			setLoadError(null);
			const [
				sedesData,
				personasData,
				insumosData,
				prestamosData,
				multasData,
				operacionesData,
			] = await Promise.all([
				getSedes(),
				getPersonas(),
				getInsumos(),
				getPrestamos(),
				getMultas(),
				getOperaciones(),
			]);

			setSedes(sedesData);
			setPersonas(personasData);
			setInsumos(insumosData);
			setPrestamos(prestamosData);
			setMultas(multasData);
			setOperaciones(operacionesData);
		} catch (error: unknown) {
			setLoadError(extractApiErrorMessage(error));
		} finally {
			setLoading(false);
		}
	}, []);

	useEffect(() => {
		void reloadAll();
	}, [reloadAll]);

	const handleReset = useCallback(async () => {
		await resetDatosSemilla();
		await reloadAll();
	}, [reloadAll]);

	return {
		sedes,
		personas,
		insumos,
		prestamos,
		multas,
		operaciones,
		loading,
		loadError,
		reloadAll,
		handleReset,
	};
}
