import type { Sede } from "@/features/sedes/types/sede.types";
import { StatusBadge } from "@/shared/components/ui/StatusBadge";
import type { Persona } from "../types/persona.types";

export interface PersonasTableProps {
	personas: Persona[];
	sedes: Sede[];
}

export function PersonasTable({ personas, sedes }: PersonasTableProps) {
	const sedesById = new Map(sedes.map((s) => [s.id, s.nombre]));

	return (
		<div className="overflow-hidden rounded-lg border border-slate-200 bg-white">
			<div className="border-b border-slate-200 px-5 py-3.5">
				<h2 className="text-base font-semibold text-[#15221B]">
					Personas registradas ({personas.length})
				</h2>
			</div>
			<div className="overflow-x-auto">
				<table className="min-w-full divide-y divide-slate-200 text-left text-sm">
					<thead className="bg-slate-50 text-xs font-medium text-slate-600">
						<tr>
							<th className="px-4 py-3">ID</th>
							<th className="px-4 py-3">Nombre</th>
							<th className="px-4 py-3">Perfil</th>
							<th className="px-4 py-3">Sede</th>
							<th className="px-4 py-3">Cupos ocupados</th>
							<th className="px-4 py-3">Estado</th>
						</tr>
					</thead>
					<tbody className="divide-y divide-slate-100 tabular-nums">
						{personas.map((persona) => (
							<tr key={persona.id} className="hover:bg-slate-50/70">
								<td className="px-4 py-3 font-medium text-[#15221B]">
									{persona.id}
								</td>
								<td className="px-4 py-3 text-slate-900">{persona.nombre}</td>
								<td className="px-4 py-3 text-slate-600">{persona.tipo}</td>
								<td className="px-4 py-3 text-slate-600">
									{sedesById.get(persona.sedeId) ?? persona.sedeId}
								</td>
								<td className="px-4 py-3 text-slate-700">
									{persona.tipo === "BIBLIOTECARIO"
										? "N/A"
										: `${persona.prestamosActivos.length} / 3`}
								</td>
								<td className="px-4 py-3">
									{persona.tipo === "BIBLIOTECARIO" ? (
										<StatusBadge label="Gestión" tone="neutral" />
									) : persona.sancionada ? (
										<StatusBadge label="Sancionada" tone="danger" />
									) : (
										<StatusBadge label="Habilitada" tone="success" />
									)}
								</td>
							</tr>
						))}
					</tbody>
				</table>
			</div>
		</div>
	);
}
