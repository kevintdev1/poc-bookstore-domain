const currencyFormatter = new Intl.NumberFormat("es-CO", {
	style: "currency",
	currency: "COP",
	maximumFractionDigits: 0,
});

export function formatCurrency(amount: number): string {
	return currencyFormatter.format(amount);
}

export function formatDateTime(iso: string | null | undefined): string {
	if (!iso) {
		return "—";
	}
	const date = new Date(iso);
	if (Number.isNaN(date.getTime())) {
		return iso;
	}
	return new Intl.DateTimeFormat("es-CO", {
		dateStyle: "medium",
		timeStyle: "short",
	}).format(date);
}

export function normalizeDateTimeLocalInput(
	value: string | undefined,
): string | undefined {
	if (!value || value.trim() === "") {
		return undefined;
	}
	// HTML datetime-local produces "YYYY-MM-DDTHH:mm"; Spring LocalDateTime accepts seconds
	return value.length === 16 ? `${value}:00` : value;
}
