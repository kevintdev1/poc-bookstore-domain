import type { Insumo } from "@/features/insumos/types/insumo.types";
import type { Persona } from "@/features/personas/types/persona.types";
import { Button } from "@/shared/components/ui/Button";
import type { FeedbackState } from "@/shared/components/ui/FeedbackBanner";
import { InputField } from "@/shared/components/ui/forms/InputField";
import { SelectField } from "@/shared/components/ui/forms/SelectField";
import { useRegistrarPrestamoForm } from "../hooks/useRegistrarPrestamoForm";

export interface RegistrarPrestamoFormProps {
	bibliotecarioId: string;
	personas: Persona[];
	insumos: Insumo[];
	onSuccess: () => Promise<void>;
	onFeedback: (feedback: FeedbackState) => void;
}

export function RegistrarPrestamoForm({
	bibliotecarioId,
	personas,
	insumos,
	onSuccess,
	onFeedback,
}: RegistrarPrestamoFormProps) {
	const { register, handleSubmit, onSubmit, errors, isSubmitting } =
		useRegistrarPrestamoForm({
			bibliotecarioId,
			onSuccess,
			onFeedback,
		});

	const personaOptions = personas.map((p) => ({
		value: p.id,
		label: `${p.nombre} — ${p.tipo} (${p.sedeId})${p.sancionada ? " [Sancionada]" : ""}`,
	}));

	const insumoOptions = insumos.map((i) => ({
		value: i.codigo,
		label: `${i.codigo} — ${i.titulo} (${i.tipo}, ${i.sedeId}) [${i.estado}]`,
	}));

	return (
		<form
			onSubmit={handleSubmit(onSubmit)}
			className="space-y-4 rounded-lg border border-slate-200 bg-white p-5"
		>
			<div className="space-y-1">
				<h2 className="text-base font-semibold text-[#15221B]">
					Registrar préstamo
				</h2>
				<p className="text-xs text-slate-600">
					Incluye todos los perfiles e insumos para probar también rechazos de
					las reglas R1, R2, R5, R6 y sede de computadora.
				</p>
			</div>

			<SelectField
				label="Persona beneficiaria"
				placeholder="Selecciona una persona"
				options={personaOptions}
				error={errors.personaId?.message}
				{...register("personaId")}
			/>

			<SelectField
				label="Insumo"
				placeholder="Selecciona un insumo"
				options={insumoOptions}
				error={errors.insumoCodigo?.message}
				{...register("insumoCodigo")}
			/>

			<InputField
				label="Fecha y hora del préstamo (opcional)"
				type="datetime-local"
				error={errors.fechaPrestamo?.message}
				{...register("fechaPrestamo")}
			/>

			<Button type="submit" disabled={isSubmitting} className="w-full">
				{isSubmitting ? "Registrando préstamo..." : "Registrar préstamo"}
			</Button>
		</form>
	);
}
