import type { Insumo } from "@/features/insumos/types/insumo.types";
import type { Persona } from "@/features/personas/types/persona.types";
import { StatusBadge } from "@/shared/components/ui/StatusBadge";
import { formatDateTime } from "@/shared/utils/formatters";
import type { Prestamo } from "../types/prestamo.types";

export interface PrestamosTableProps {
	prestamos: Prestamo[];
	personasById: Map<string, Persona>;
	insumosByCode: Map<string, Insumo>;
	onSelectForReturn: (insumoCodigo: string) => void;
}

export function PrestamosTable({
	prestamos,
	personasById,
	insumosByCode,
	onSelectForReturn,
}: PrestamosTableProps) {
	if (prestamos.length === 0) {
		return (
			<div className="rounded-lg border border-dashed border-slate-300 bg-white p-8 text-center text-sm text-slate-600">
				No hay préstamos registrados todavía. Usa el formulario de la izquierda
				para entregar el primer insumo.
			</div>
		);
	}

	return (
		<div className="overflow-hidden rounded-lg border border-slate-200 bg-white">
			<div className="border-b border-slate-200 px-5 py-3.5">
				<h2 className="text-base font-semibold text-[#15221B]">
					Préstamos registrados ({prestamos.length})
				</h2>
			</div>
			<div className="overflow-x-auto">
				<table className="min-w-full divide-y divide-slate-200 text-left text-sm">
					<thead className="bg-slate-50 text-xs font-medium text-slate-600">
						<tr>
							<th className="px-4 py-3">Préstamo</th>
							<th className="px-4 py-3">Persona</th>
							<th className="px-4 py-3">Insumo</th>
							<th className="px-4 py-3">Fecha límite</th>
							<th className="px-4 py-3">Estado</th>
							<th className="px-4 py-3 text-right">Acción</th>
						</tr>
					</thead>
					<tbody className="divide-y divide-slate-100 tabular-nums">
						{prestamos.map((prestamo) => {
							const persona = personasById.get(prestamo.personaId);
							const insumo = insumosByCode.get(prestamo.insumoCodigo);

							return (
								<tr key={prestamo.id} className="hover:bg-slate-50/70">
									<td className="px-4 py-3 font-medium text-[#15221B]">
										<div>{prestamo.id}</div>
										<div className="text-xs font-normal text-slate-500">
											{formatDateTime(prestamo.fechaPrestamo)}
										</div>
									</td>
									<td className="px-4 py-3">
										<div className="font-medium text-slate-900">
											{persona?.nombre ?? prestamo.personaId}
										</div>
										<div className="text-xs text-slate-500">
											{persona?.tipo}
										</div>
									</td>
									<td className="px-4 py-3">
										<div className="font-medium text-slate-900">
											{insumo?.titulo ?? prestamo.insumoCodigo}
										</div>
										<div className="text-xs text-slate-500">
											{prestamo.insumoCodigo} ({insumo?.tipo})
										</div>
									</td>
									<td className="px-4 py-3 text-xs text-slate-700">
										<div>{formatDateTime(prestamo.fechaLimite)}</div>
										{prestamo.fechaDevolucion && (
											<div className="text-slate-500">
												Devuelto: {formatDateTime(prestamo.fechaDevolucion)}
											</div>
										)}
									</td>
									<td className="px-4 py-3">
										{prestamo.estado === "DEVUELTO" ? (
											<StatusBadge label="Devuelto" tone="neutral" />
										) : prestamo.retrasado ? (
											<StatusBadge label="Retrasado" tone="danger" />
										) : (
											<StatusBadge label="Activo" tone="success" />
										)}
									</td>
									<td className="px-4 py-3 text-right">
										{prestamo.estado === "ACTIVO" && (
											<button
												type="button"
												onClick={() => onSelectForReturn(prestamo.insumoCodigo)}
												className="cursor-pointer rounded px-2.5 py-1 text-xs font-medium text-[#1B5E42] ring-1 ring-[#1B5E42]/30 hover:bg-[#1B5E42]/5"
											>
												Devolver
											</button>
										)}
									</td>
								</tr>
							);
						})}
					</tbody>
				</table>
			</div>
		</div>
	);
}
