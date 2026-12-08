import type { Insumo } from "@/features/insumos/types/insumo.types";
import { Button } from "@/shared/components/ui/Button";
import type { FeedbackState } from "@/shared/components/ui/FeedbackBanner";
import { InputField } from "@/shared/components/ui/forms/InputField";
import { SelectField } from "@/shared/components/ui/forms/SelectField";
import { useRegistrarDevolucionForm } from "../hooks/useRegistrarDevolucionForm";

export interface RegistrarDevolucionFormProps {
	bibliotecarioId: string;
	insumos: Insumo[];
	selectedInsumoCodigo: string;
	onSuccess: () => Promise<void>;
	onFeedback: (feedback: FeedbackState) => void;
}

export function RegistrarDevolucionForm({
	bibliotecarioId,
	insumos,
	selectedInsumoCodigo,
	onSuccess,
	onFeedback,
}: RegistrarDevolucionFormProps) {
	const { register, handleSubmit, onSubmit, errors, isSubmitting } =
		useRegistrarDevolucionForm({
			bibliotecarioId,
			selectedInsumoCodigo,
			onSuccess,
			onFeedback,
		});

	const insumoOptions = insumos.map((i) => ({
		value: i.codigo,
		label: `${i.codigo} — ${i.titulo} (${i.tipo}) [${i.estado}]`,
	}));

	return (
		<form
			onSubmit={handleSubmit(onSubmit)}
			className="space-y-4 rounded-lg border border-slate-200 bg-white p-5"
		>
			<div className="space-y-1">
				<h2 className="text-base font-semibold text-[#15221B]">
					Registrar devolución
				</h2>
				<p className="text-xs text-slate-600">
					Indica una fecha posterior al límite para simular retrasos y generar
					multas en vivo, o intenta devolver un insumo disponible para probar
					R3.
				</p>
			</div>

			<SelectField
				label="Insumo a devolver"
				placeholder="Selecciona el insumo"
				options={insumoOptions}
				error={errors.insumoCodigo?.message}
				{...register("insumoCodigo")}
			/>

			<InputField
				label="Fecha y hora de devolución (opcional)"
				type="datetime-local"
				error={errors.fechaDevolucion?.message}
				{...register("fechaDevolucion")}
			/>

			<Button
				type="submit"
				variant="secondary"
				disabled={isSubmitting}
				className="w-full"
			>
				{isSubmitting ? "Registrando devolución..." : "Registrar devolución"}
			</Button>
		</form>
	);
}
