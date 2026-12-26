import { HttpErrorResponse } from '@angular/common/http';

export function apiErrorMessage(response: HttpErrorResponse, fallback: string): string {
  const body = response.error;
  if (body?.fields && typeof body.fields === 'object') {
    const fieldMessage = Object.values(body.fields as Record<string, unknown>)
      .find((value): value is string => typeof value === 'string' && value.trim().length > 0);
    if (fieldMessage) return fieldMessage;
  }
  return typeof body?.message === 'string' && body.message.trim() ? body.message : fallback;
}
