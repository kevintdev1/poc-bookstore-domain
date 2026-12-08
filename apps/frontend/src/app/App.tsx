import { useMemo, useState } from "react";
import { RegistrarAporteForm } from "@/features/aportes/components/RegistrarAporteForm";
import { InsumosCatalog } from "@/features/insumos/components/InsumosCatalog";
import {
	MultasTable,
	OperacionesLog,
} from "@/features/multas/components/MultasTable";
import { PersonasTable } from "@/features/personas/components/PersonasTable";
import { PrestamosTable } from "@/features/prestamos/components/PrestamosTable";
import { RegistrarDevolucionForm } from "@/features/prestamos/components/RegistrarDevolucionForm";
import { RegistrarPrestamoForm } from "@/features/prestamos/components/RegistrarPrestamoForm";
import { Button } from "@/shared/components/ui/Button";
import {
	FeedbackBanner,
	type FeedbackState,
} from "@/shared/components/ui/FeedbackBanner";
import { extractApiErrorMessage } from "@/shared/http/apiError";
import { useBibliotecaData } from "./useBibliotecaData";

type ActiveTab = "circulacion" | "catalogo" | "aportes" | "personas";

const TABS: { id: ActiveTab; label: string }[] = [
	{ id: "circulacion", label: "Préstamos y devoluciones" },
	{ id: "catalogo", label: "Catálogo de insumos" },
	{ id: "aportes", label: "Aportes" },
	{ id: "personas", label: "Personas, multas y registro" },
];

export function App() {
	const {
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
	} = useBibliotecaData();

	const [activeTab, setActiveTab] = useState<ActiveTab>("circulacion");
	const [selectedBibliotecarioId, setSelectedBibliotecarioId] = useState("");
	const [selectedReturnInsumo, setSelectedReturnInsumo] = useState("");
	const [feedback, setFeedback] = useState<FeedbackState | null>(null);
	const [resetting, setResetting] = useState(false);

	const bibliotecarios = useMemo(
		() => personas.filter((p) => p.tipo === "BIBLIOTECARIO"),
		[personas],
	);

	const effectiveBibliotecarioId =
		selectedBibliotecarioId || bibliotecarios[0]?.id || "PER-BIB-1";

	const personasById = useMemo(
		() => new Map(personas.map((p) => [p.id, p])),
		[personas],
	);

	const insumosByCode = useMemo(
		() => new Map(insumos.map((i) => [i.codigo, i])),
		[insumos],
	);

	const prestamosActivosCount = prestamos.filter(
		(p) => p.estado === "ACTIVO",
	).length;
	const multasPendientesCount = multas.filter(
		(m) => m.estado === "PENDIENTE",
	).length;

	const onResetClick = async () => {
		setResetting(true);
		try {
			await handleReset();
			setSelectedReturnInsumo("");
			setFeedback({
				type: "success",
				message: "Datos semilla reiniciados al estado inicial.",
			});
		} catch (error: unknown) {
			setFeedback({
				type: "error",
				message: extractApiErrorMessage(error),
			});
		} finally {
			setResetting(false);
		}
	};

	return (
		<div className="min-h-screen bg-[#F7F8F6] text-[#15221B]">
			<header className="border-b border-slate-200 bg-white">
				<div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-6 py-4">
					<div>
						<h1 className="text-xl font-bold tracking-tight text-[#15221B]">
							Mesa de circulación — POC Biblioteca
						</h1>
						<p className="text-xs text-slate-600">
							Interfaz sobre Spring Boot (dominio violando los 4 pilares de la
							POO)
						</p>
					</div>

					<div className="flex flex-wrap items-center gap-3">
						<div className="flex items-center gap-2 text-xs text-slate-600">
							<label htmlFor="bibliotecario-turno" className="font-medium">
								Bibliotecario en turno
							</label>
							<select
								id="bibliotecario-turno"
								value={effectiveBibliotecarioId}
								onChange={(e) => setSelectedBibliotecarioId(e.target.value)}
								className="rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs font-medium text-[#15221B]"
							>
								{bibliotecarios.map((bib) => (
									<option key={bib.id} value={bib.id}>
										{bib.nombre} ({bib.id})
									</option>
								))}
							</select>
						</div>

						<Button
							type="button"
							variant="secondary"
							onClick={onResetClick}
							disabled={resetting}
							className="px-3 py-1.5 text-xs"
						>
							{resetting ? "Reiniciando..." : "Reiniciar datos"}
						</Button>
					</div>
				</div>

				<nav
					aria-label="Secciones de la biblioteca"
					className="mx-auto flex max-w-6xl gap-1 overflow-x-auto px-6"
				>
					{TABS.map((tab) => {
						const isActive = activeTab === tab.id;
						const countBadge =
							tab.id === "circulacion" && prestamosActivosCount > 0
								? prestamosActivosCount
								: tab.id === "personas" && multasPendientesCount > 0
									? multasPendientesCount
									: null;

						return (
							<button
								key={tab.id}
								type="button"
								onClick={() => setActiveTab(tab.id)}
								className={`cursor-pointer border-b-2 px-3 py-2.5 text-sm font-medium whitespace-nowrap transition-colors ${
									isActive
										? "border-[#1B5E42] text-[#1B5E42]"
										: "border-transparent text-slate-600 hover:text-[#15221B]"
								}`}
							>
								{tab.label}
								{countBadge !== null && (
									<span className="ml-2 rounded-full bg-slate-100 px-1.5 py-0.5 text-xs text-slate-700 tabular-nums">
										{countBadge}
									</span>
								)}
							</button>
						);
					})}
				</nav>
			</header>

			<main className="mx-auto max-w-6xl space-y-6 px-6 py-6">
				<FeedbackBanner
					feedback={feedback}
					onDismiss={() => setFeedback(null)}
				/>

				{loadError && (
					<div
						role="alert"
						className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900"
					>
						<span>
							No se pudo cargar el estado desde el backend: {loadError}
						</span>
						<Button
							type="button"
							variant="secondary"
							onClick={() => void reloadAll()}
							className="px-3 py-1 text-xs"
						>
							Reintentar
						</Button>
					</div>
				)}

				{loading ? (
					<p className="text-sm text-slate-600">
						Cargando datos de la biblioteca...
					</p>
				) : (
					<>
						{activeTab === "circulacion" && (
							<div className="grid items-start gap-6 lg:grid-cols-12">
								<div className="space-y-6 lg:col-span-4">
									<RegistrarPrestamoForm
										bibliotecarioId={effectiveBibliotecarioId}
										personas={personas}
										insumos={insumos}
										onSuccess={reloadAll}
										onFeedback={setFeedback}
									/>

									<RegistrarDevolucionForm
										bibliotecarioId={effectiveBibliotecarioId}
										insumos={insumos}
										selectedInsumoCodigo={selectedReturnInsumo}
										onSuccess={async () => {
											setSelectedReturnInsumo("");
											await reloadAll();
										}}
										onFeedback={setFeedback}
									/>
								</div>

								<div className="lg:col-span-8">
									<PrestamosTable
										prestamos={prestamos}
										personasById={personasById}
										insumosByCode={insumosByCode}
										onSelectForReturn={setSelectedReturnInsumo}
									/>
								</div>
							</div>
						)}

						{activeTab === "catalogo" && (
							<InsumosCatalog insumos={insumos} sedes={sedes} />
						)}

						{activeTab === "aportes" && (
							<RegistrarAporteForm
								bibliotecarioId={effectiveBibliotecarioId}
								personas={personas}
								sedes={sedes}
								onSuccess={reloadAll}
								onFeedback={setFeedback}
							/>
						)}

						{activeTab === "personas" && (
							<div className="space-y-6">
								<PersonasTable personas={personas} sedes={sedes} />
								<MultasTable
									bibliotecarioId={effectiveBibliotecarioId}
									multas={multas}
									personasById={personasById}
									onSuccess={reloadAll}
									onFeedback={setFeedback}
								/>
								<OperacionesLog operaciones={operaciones} />
							</div>
						)}
					</>
				)}
			</main>
		</div>
	);
}
