import { z } from "zod";

export const nonEmptyString = (fieldName: string) =>
	z.string().trim().min(1, `${fieldName} es obligatorio.`);
