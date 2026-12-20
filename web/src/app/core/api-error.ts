import { HttpErrorResponse } from '@angular/common/http';

/**
 * Turns an HttpClient error into a message for the page. The API returns RFC 9457 problem
 * details, so use their `detail` when there is one.
 */
export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'Could not reach the API. Is it running on port 8080?';
    }
    const detail = (error.error as { detail?: unknown } | null)?.detail;
    if (typeof detail === 'string' && detail.length > 0) {
      return detail;
    }
    return `The API answered ${error.status} ${error.statusText}.`.replace(/ \.$/, '.');
  }
  return 'Something went wrong.';
}
