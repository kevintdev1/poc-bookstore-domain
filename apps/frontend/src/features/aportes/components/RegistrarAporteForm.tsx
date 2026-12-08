import type { Persona } from "@/features/personas/types/persona.types";
import type { Sede } from "@/features/sedes/types/sede.types";
import { Button } from "@/shared/components/ui/Button";
import type { FeedbackState } from "@/shared/components/ui/FeedbackBanner";
import { InputField } from "@/shared/components/ui/forms/InputField";
import { SelectField } from "@/shared/components/ui/forms/SelectField";
import { useRegistrarAporteForm } from "../hooks/useRegistrarAporteForm";

export interface RegistrarAporteFormProps {
	bibliotecarioId: string;
	personas: Persona[];
	sedes: Sede[];
	onSuccess: () => Promise<void>;
	onFeedback: (feedback: FeedbackState) => void;
}

const TIPO_INSUMO_OPTIONS = [
	{ value: "LIBRO", label: "Libro (requiere autor)" },
	{ value: "REVISTA", label: "Revista (requiere edición)" },
	{ value: "DVD", label: "DVD (requiere duración en minutos)" },
	{ value: "COMPUTADORA", label: "Computadora (requiere especificaciones)" },
];

export function RegistrarAporteForm({
	bibliotecarioId,
	personas,
	sedes,
	onSuccess,
	onFeedback,
}: RegistrarAporteFormProps) {
	const {
		register,
		handleSubmit,
		onSubmit,
		errors,
		isSubmitting,
		tipoSeleccionado,
	} = useRegistrarAporteForm({
		bibliotecarioId,
		onSuccess,
		onFeedback,
	});

	const personaOptions = personas.map((p) => ({
		value: p.id,
		label: `${p.nombre} — ${p.tipo} (${p.sedeId})`,
	}));

	const sedeOptions = sedes.map((s) => ({
		value: s.id,
		label: `${s.nombre} (${s.id})`,
	}));

	return (
		<form
			onSubmit={handleSubmit(onSubmit)}
			className="max-w-2xl space-y-5 rounded-lg border border-slate-200 bg-white p-6"
		>
			<div className="space-y-1">
				<h2 className="text-base font-semibold text-[#15221B]">
					Registrar aporte de nuevo material
				</h2>
				<p className="text-sm text-slate-600">
					Solo Profesor e Investigador pueden aportar nuevos insumos (regla R4).
					Puedes seleccionar cualquier perfil para verificar el rechazo del
					backend.
				</p>
			</div>

			<div className="grid gap-4 sm:grid-cols-2">
				<SelectField
					label="Persona que aporta"
					placeholder="Selecciona quién aporta"
					options={personaOptions}
					error={errors.personaId?.message}
					{...register("personaId")}
				/>

				<SelectField
					label="Sede destino"
					placeholder="Selecciona la sede"
					options={sedeOptions}
					error={errors.sedeId?.message}
					{...register("sedeId")}
				/>
			</div>

			<div className="grid gap-4 sm:grid-cols-2">
				<InputField
					label="Código único"
					placeholder="Ej. INS-DVD-99"
					error={errors.codigo?.message}
					{...register("codigo")}
				/>

				<SelectField
					label="Tipo de insumo"
					options={TIPO_INSUMO_OPTIONS}
					error={errors.tipo?.message}
					{...register("tipo")}
				/>
			</div>

			<InputField
				label="Título"
				placeholder="Ej. Arquitectura Limpia"
				error={errors.titulo?.message}
				{...register("titulo")}
			/>

			{tipoSeleccionado === "LIBRO" && (
				<InputField
					label="Autor"
					placeholder="Ej. Robert C. Martin"
					error={errors.autor?.message}
					{...register("autor")}
				/>
			)}

			{tipoSeleccionado === "REVISTA" && (
				<InputField
					label="Edición"
					placeholder="Ej. Vol. 44 No. 1"
					error={errors.edicion?.message}
					{...register("edicion")}
				/>
			)}

			{tipoSeleccionado === "DVD" && (
				<InputField
					label="Duración (minutos)"
					type="number"
					min={1}
					placeholder="Ej. 95"
					error={errors.duracionMinutos?.message}
					{...register("duracionMinutos")}
				/>
			)}

			{tipoSeleccionado === "COMPUTADORA" && (
				<InputField
					label="Especificaciones técnicas"
					placeholder="Ej. 32GB RAM / 1TB SSD"
					error={errors.especificaciones?.message}
					{...register("especificaciones")}
				/>
			)}

			<Button type="submit" disabled={isSubmitting}>
				{isSubmitting ? "Registrando aporte..." : "Registrar aporte"}
			</Button>
		</form>
	);
}
