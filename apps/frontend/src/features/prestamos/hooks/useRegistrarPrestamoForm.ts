import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import type { FeedbackState } from "@/shared/components/ui/FeedbackBanner";
import { ApiError, extractApiErrorMessage } from "@/shared/http/apiError";
import {
	formatDateTime,
	normalizeDateTimeLocalInput,
} from "@/shared/utils/formatters";
import { registrarPrestamoSchema } from "../schemas/prestamo.schemas";
import { registrarPrestamo } from "../services/prestamosService";
import type { RegistrarPrestamoFormValues } from "../types/prestamo.types";

interface UseRegistrarPrestamoFormOptions {
	bibliotecarioId: string;
	onSuccess: () => Promise<void>;
	onFeedback: (feedback: FeedbackState) => void;
}

export function useRegistrarPrestamoForm({
	bibliotecarioId,
	onSuccess,
	onFeedback,
}: UseRegistrarPrestamoFormOptions) {
	const {
		register,
		handleSubmit,
		reset,
		formState: { errors, isSubmitting },
	} = useForm<RegistrarPrestamoFormValues>({
		resolver: zodResolver(registrarPrestamoSchema),
		defaultValues: {
			personaId: "",
			insumoCodigo: "",
			fechaPrestamo: "",
		},
	});

	const onSubmit = async (values: RegistrarPrestamoFormValues) => {
		try {
			const prestamo = await registrarPrestamo({
				bibliotecarioId,
				personaId: values.personaId,
				insumoCodigo: values.insumoCodigo,
				fechaPrestamo: normalizeDateTimeLocalInput(values.fechaPrestamo),
			});
			onFeedback({
				type: "success",
				message: `Préstamo ${prestamo.id} registrado. Fecha límite: ${formatDateTime(prestamo.fechaLimite)}.`,
			});
			reset();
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
