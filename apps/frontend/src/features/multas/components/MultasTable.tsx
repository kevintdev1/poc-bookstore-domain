import type { Persona } from "@/features/personas/types/persona.types";
import { Button } from "@/shared/components/ui/Button";
import type { FeedbackState } from "@/shared/components/ui/FeedbackBanner";
import { StatusBadge } from "@/shared/components/ui/StatusBadge";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { usePagarMulta } from "../hooks/usePagarMulta";
import type { Multa, Operacion } from "../types/multa.types";

export interface MultasTableProps {
	bibliotecarioId: string;
	multas: Multa[];
	personasById: Map<string, Persona>;
	onSuccess: () => Promise<void>;
	onFeedback: (feedback: FeedbackState) => void;
}

export function MultasTable({
	bibliotecarioId,
	multas,
	personasById,
	onSuccess,
	onFeedback,
}: MultasTableProps) {
	const { payingId, handlePagarMulta } = usePagarMulta({
		bibliotecarioId,
		onSuccess,
		onFeedback,
	});

	if (multas.length === 0) {
		return (
			<div className="rounded-lg border border-dashed border-slate-300 bg-white p-6 text-center text-sm text-slate-600">
				No hay multas registradas. Devuelve un préstamo con fecha posterior al
				límite para generar una multa.
			</div>
		);
	}

	return (
		<div className="overflow-hidden rounded-lg border border-slate-200 bg-white">
			<div className="border-b border-slate-200 px-5 py-3.5">
				<h2 className="text-base font-semibold text-[#15221B]">
					Multas ({multas.length})
				</h2>
			</div>
			<div className="overflow-x-auto">
				<table className="min-w-full divide-y divide-slate-200 text-left text-sm">
					<thead className="bg-slate-50 text-xs font-medium text-slate-600">
						<tr>
							<th className="px-4 py-3">Multa</th>
							<th className="px-4 py-3">Persona</th>
							<th className="px-4 py-3">Retraso</th>
							<th className="px-4 py-3">Monto</th>
							<th className="px-4 py-3">Estado</th>
							<th className="px-4 py-3 text-right">Acción</th>
						</tr>
					</thead>
					<tbody className="divide-y divide-slate-100 tabular-nums">
						{multas.map((multa) => {
							const persona = personasById.get(multa.personaId);
							return (
								<tr key={multa.id} className="hover:bg-slate-50/70">
									<td className="px-4 py-3 font-medium text-[#15221B]">
										<div>{multa.id}</div>
										<div className="text-xs font-normal text-slate-500">
											{multa.prestamoId} · {multa.insumoCodigo}
										</div>
									</td>
									<td className="px-4 py-3 text-slate-900">
										{persona?.nombre ?? multa.personaId}
									</td>
									<td className="px-4 py-3 text-slate-600">
										{multa.unidadesRetraso} {multa.unidadTiempo.toLowerCase()}
									</td>
									<td className="px-4 py-3 font-semibold text-slate-900">
										{formatCurrency(multa.monto)}
									</td>
									<td className="px-4 py-3">
										<StatusBadge
											label={
												multa.estado === "PENDIENTE" ? "Pendiente" : "Pagada"
											}
											tone={multa.estado === "PENDIENTE" ? "danger" : "success"}
										/>
									</td>
									<td className="px-4 py-3 text-right">
										{multa.estado === "PENDIENTE" ? (
											<Button
												type="button"
												variant="primary"
												disabled={payingId === multa.id}
												onClick={() => handlePagarMulta(multa.id)}
												className="px-3 py-1.5 text-xs"
											>
												{payingId === multa.id
													? "Registrando..."
													: "Pagar multa"}
											</Button>
										) : (
											<span className="text-xs text-slate-500">
												{formatDateTime(multa.fechaPago)}
											</span>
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

export interface OperacionesLogProps {
	operaciones: Operacion[];
}

export function OperacionesLog({ operaciones }: OperacionesLogProps) {
	return (
		<div className="overflow-hidden rounded-lg border border-slate-200 bg-white">
			<div className="border-b border-slate-200 px-5 py-3.5">
				<h2 className="text-base font-semibold text-[#15221B]">
					Bitácora de operaciones ({operaciones.length})
				</h2>
			</div>
			{operaciones.length === 0 ? (
				<p className="p-5 text-sm text-slate-500">
					Aún no se registran operaciones en esta sesión.
				</p>
			) : (
				<ul className="divide-y divide-slate-100 text-sm">
					{operaciones.map((op) => (
						<li
							key={op.id}
							className="flex flex-wrap items-baseline justify-between gap-2 px-5 py-3"
						>
							<div className="space-y-0.5">
								<div className="flex items-center gap-2">
									<StatusBadge label={op.tipo} tone="neutral" />
									<span className="font-medium text-[#15221B]">{op.id}</span>
									<span className="text-xs text-slate-500">
										Registrada por {op.bibliotecarioId}
									</span>
								</div>
								<p className="text-slate-700">{op.detalle}</p>
							</div>
							<span className="text-xs text-slate-500 tabular-nums">
								{formatDateTime(op.fecha)}
							</span>
						</li>
					))}
				</ul>
			)}
		</div>
	);
}
