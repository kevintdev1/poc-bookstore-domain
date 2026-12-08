import { useState } from "react";
import type { Sede } from "@/features/sedes/types/sede.types";
import { StatusBadge } from "@/shared/components/ui/StatusBadge";
import type { Insumo } from "../types/insumo.types";

export interface InsumosCatalogProps {
	insumos: Insumo[];
	sedes: Sede[];
}

function getDatoPropio(insumo: Insumo): string {
	switch (insumo.tipo) {
		case "LIBRO":
			return `Autor: ${insumo.autor ?? "—"}`;
		case "REVISTA":
			return `Edición: ${insumo.edicion ?? "—"}`;
		case "DVD":
			return `Duración: ${insumo.duracionMinutos ?? "—"} min`;
		case "COMPUTADORA":
			return `Specs: ${insumo.especificaciones ?? "—"}`;
	}
}

export function InsumosCatalog({ insumos, sedes }: InsumosCatalogProps) {
	const [sedeFilter, setSedeFilter] = useState("");
	const [tipoFilter, setTipoFilter] = useState("");
	const [estadoFilter, setEstadoFilter] = useState("");

	const sedesById = new Map(sedes.map((s) => [s.id, s.nombre]));

	const filtered = insumos.filter((item) => {
		if (sedeFilter && item.sedeId !== sedeFilter) return false;
		if (tipoFilter && item.tipo !== tipoFilter) return false;
		if (estadoFilter && item.estado !== estadoFilter) return false;
		return true;
	});

	return (
		<div className="space-y-4">
			<div className="flex flex-wrap items-center gap-3 rounded-lg border border-slate-200 bg-white p-4">
				<select
					aria-label="Filtrar por sede"
					value={sedeFilter}
					onChange={(e) => setSedeFilter(e.target.value)}
					className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-800"
				>
					<option value="">Todas las sedes</option>
					{sedes.map((s) => (
						<option key={s.id} value={s.id}>
							{s.nombre}
						</option>
					))}
				</select>

				<select
					aria-label="Filtrar por tipo de insumo"
					value={tipoFilter}
					onChange={(e) => setTipoFilter(e.target.value)}
					className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-800"
				>
					<option value="">Todos los tipos</option>
					<option value="LIBRO">Libro</option>
					<option value="REVISTA">Revista</option>
					<option value="DVD">DVD</option>
					<option value="COMPUTADORA">Computadora</option>
				</select>

				<select
					aria-label="Filtrar por estado"
					value={estadoFilter}
					onChange={(e) => setEstadoFilter(e.target.value)}
					className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-800"
				>
					<option value="">Todos los estados</option>
					<option value="DISPONIBLE">Disponible</option>
					<option value="PRESTADO">Prestado</option>
				</select>

				<span className="ml-auto text-xs text-slate-500 tabular-nums">
					Mostrando {filtered.length} de {insumos.length} insumos
				</span>
			</div>

			<div className="overflow-hidden rounded-lg border border-slate-200 bg-white">
				<div className="overflow-x-auto">
					<table className="min-w-full divide-y divide-slate-200 text-left text-sm">
						<thead className="bg-slate-50 text-xs font-medium text-slate-600">
							<tr>
								<th className="px-4 py-3">Código</th>
								<th className="px-4 py-3">Título</th>
								<th className="px-4 py-3">Tipo</th>
								<th className="px-4 py-3">Dato propio</th>
								<th className="px-4 py-3">Sede</th>
								<th className="px-4 py-3">Estado</th>
							</tr>
						</thead>
						<tbody className="divide-y divide-slate-100">
							{filtered.map((insumo) => (
								<tr key={insumo.codigo} className="hover:bg-slate-50/70">
									<td className="px-4 py-3 font-medium text-[#15221B] tabular-nums">
										{insumo.codigo}
									</td>
									<td className="px-4 py-3 text-slate-900">{insumo.titulo}</td>
									<td className="px-4 py-3 text-slate-600">{insumo.tipo}</td>
									<td className="px-4 py-3 text-xs text-slate-600">
										{getDatoPropio(insumo)}
									</td>
									<td className="px-4 py-3 text-slate-600">
										{sedesById.get(insumo.sedeId) ?? insumo.sedeId}
									</td>
									<td className="px-4 py-3">
										<StatusBadge
											label={
												insumo.estado === "DISPONIBLE"
													? "Disponible"
													: "Prestado"
											}
											tone={
												insumo.estado === "DISPONIBLE" ? "success" : "warning"
											}
										/>
									</td>
								</tr>
							))}
						</tbody>
					</table>
				</div>
			</div>
		</div>
	);
}
