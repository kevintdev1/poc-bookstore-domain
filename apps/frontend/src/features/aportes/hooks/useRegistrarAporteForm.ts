import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import type { FeedbackState } from "@/shared/components/ui/FeedbackBanner";
import { ApiError, extractApiErrorMessage } from "@/shared/http/apiError";
import { registrarAporteSchema } from "../schemas/aporte.schemas";
import { registrarAporte } from "../services/aportesService";
import type { RegistrarAporteFormValues } from "../types/aporte.types";

interface UseRegistrarAporteFormOptions {
	bibliotecarioId: string;
	onSuccess: () => Promise<void>;
	onFeedback: (feedback: FeedbackState) => void;
}

export function useRegistrarAporteForm({
	bibliotecarioId,
	onSuccess,
	onFeedback,
}: UseRegistrarAporteFormOptions) {
	const {
		register,
		handleSubmit,
		watch,
		reset,
		formState: { errors, isSubmitting },
	} = useForm<RegistrarAporteFormValues>({
		resolver: zodResolver(registrarAporteSchema),
		defaultValues: {
			personaId: "",
			sedeId: "",
			codigo: "",
			titulo: "",
			tipo: "LIBRO",
			autor: "",
			edicion: "",
			duracionMinutos: "",
			especificaciones: "",
		},
	});

	const tipoSeleccionado = watch("tipo");

	const onSubmit = async (values: RegistrarAporteFormValues) => {
		try {
			const response = await registrarAporte({
				bibliotecarioId,
				personaId: values.personaId,
				sedeId: values.sedeId,
				codigo: values.codigo,
				titulo: values.titulo,
				tipo: values.tipo,
				autor: values.tipo === "LIBRO" ? (values.autor ?? null) : null,
				edicion: values.tipo === "REVISTA" ? (values.edicion ?? null) : null,
				duracionMinutos:
					values.tipo === "DVD" && values.duracionMinutos
						? Number(values.duracionMinutos)
						: null,
				especificaciones:
					values.tipo === "COMPUTADORA"
						? (values.especificaciones ?? null)
						: null,
			});

			onFeedback({
				type: "success",
				message: `Aporte registrado: ${response.insumo.tipo} "${response.insumo.titulo}" (${response.insumo.codigo}) disponible en ${response.insumo.sedeId}.`,
			});
			reset({
				personaId: "",
				sedeId: "",
				codigo: "",
				titulo: "",
				tipo: "LIBRO",
				autor: "",
				edicion: "",
				duracionMinutos: "",
				especificaciones: "",
			});
			await onSuccess();
		} catch (error: unknown) {
			onFeedback({
				type: "error",
				message: extractApiErrorMessage(error),
				rule: error instanceof ApiError ? error.rule : undefined,
			});
		}
	};

	return {
		register,
		handleSubmit,
		onSubmit,
		errors,
		isSubmitting,
		tipoSeleccionado,
	};
}
