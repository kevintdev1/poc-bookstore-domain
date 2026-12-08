import { zodResolver } from "@hookform/resolvers/zod";
import { useEffect } from "react";
import { useForm } from "react-hook-form";
import type { FeedbackState } from "@/shared/components/ui/FeedbackBanner";
import { ApiError, extractApiErrorMessage } from "@/shared/http/apiError";
import {
	formatCurrency,
	normalizeDateTimeLocalInput,
} from "@/shared/utils/formatters";
import { registrarDevolucionSchema } from "../schemas/prestamo.schemas";
import { registrarDevolucion } from "../services/prestamosService";
import type { RegistrarDevolucionFormValues } from "../types/prestamo.types";

interface UseRegistrarDevolucionFormOptions {
	bibliotecarioId: string;
	selectedInsumoCodigo: string;
	onSuccess: () => Promise<void>;
	onFeedback: (feedback: FeedbackState) => void;
}

export function useRegistrarDevolucionForm({
	bibliotecarioId,
	selectedInsumoCodigo,
	onSuccess,
	onFeedback,
}: UseRegistrarDevolucionFormOptions) {
	const {
		register,
		handleSubmit,
		reset,
		setValue,
		formState: { errors, isSubmitting },
	} = useForm<RegistrarDevolucionFormValues>({
		resolver: zodResolver(registrarDevolucionSchema),
		defaultValues: {
			insumoCodigo: "",
			fechaDevolucion: "",
		},
	});

	useEffect(() => {
		if (selectedInsumoCodigo) {
			setValue("insumoCodigo", selectedInsumoCodigo, { shouldValidate: true });
		}
	}, [selectedInsumoCodigo, setValue]);

	const onSubmit = async (values: RegistrarDevolucionFormValues) => {
		try {
			const response = await registrarDevolucion({
				bibliotecarioId,
				insumoCodigo: values.insumoCodigo,
				fechaDevolucion: normalizeDateTimeLocalInput(values.fechaDevolucion),
			});

			if (response.multaGenerada) {
				const multa = response.multaGenerada;
				onFeedback({
					type: "success",
					message: `Devolución registrada con retraso (${multa.unidadesRetraso} ${multa.unidadTiempo.toLowerCase()}). Se generó la multa ${multa.id} por ${formatCurrency(multa.monto)} y la persona quedó sancionada.`,
				});
			} else {
				onFeedback({
					type: "success",
					message: `Devolución del insumo ${response.insumo.codigo} registrada a tiempo, sin multa.`,
				});
			}

			reset({ insumoCodigo: "", fechaDevolucion: "" });
			await onSuccess();
		} catch (error: unknown) {
			onFeedback({
				type: "error",
				message: extractApiErrorMessage(error),
				rule: error instanceof ApiError ? error.rule : undefined,
			});
		}
	};

	return { register, handleSubmit, onSubmit, errors, isSubmitting };
}
