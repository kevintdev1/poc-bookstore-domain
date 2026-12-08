import { useState } from "react";
import type { FeedbackState } from "@/shared/components/ui/FeedbackBanner";
import { ApiError, extractApiErrorMessage } from "@/shared/http/apiError";
import { formatCurrency } from "@/shared/utils/formatters";
import { pagarMulta } from "../services/multasService";

interface UsePagarMultaOptions {
	bibliotecarioId: string;
	onSuccess: () => Promise<void>;
	onFeedback: (feedback: FeedbackState) => void;
}

export function usePagarMulta({
	bibliotecarioId,
	onSuccess,
	onFeedback,
}: UsePagarMultaOptions) {
	const [payingId, setPayingId] = useState<string | null>(null);

	const handlePagarMulta = async (multaId: string) => {
		setPayingId(multaId);
		try {
			const response = await pagarMulta(multaId, bibliotecarioId);
			const estadoPersona = response.personaSancionada
				? `La persona sigue sancionada (${response.multasPendientesRestantes} multa pendiente).`
				: "Todas sus multas están pagadas; la persona quedó habilitada.";

			onFeedback({
				type: "success",
				message: `Multa ${response.multa.id} (${formatCurrency(response.multa.monto)}) marcada como pagada. ${estadoPersona}`,
			});
			await onSuccess();
		} catch (error: unknown) {
			onFeedback({
				type: "error",
				message: extractApiErrorMessage(error),
				rule: error instanceof ApiError ? error.rule : undefined,
			});
		} finally {
			setPayingId(null);
		}
	};

	return { payingId, handlePagarMulta };
}
