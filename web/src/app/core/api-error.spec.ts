import { HttpErrorResponse } from '@angular/common/http';
import { errorMessage } from './api-error';

describe('errorMessage', () => {
  it('uses the problem detail when the API sends one', () => {
    const error = new HttpErrorResponse({
      status: 404,
      statusText: 'Not Found',
      error: { title: 'Not found', detail: 'Ride 99 not found' },
    });
    expect(errorMessage(error)).toBe('Ride 99 not found');
  });

  it('explains when the API cannot be reached', () => {
    const error = new HttpErrorResponse({ status: 0, statusText: 'Unknown Error' });
    expect(errorMessage(error)).toContain('Could not reach the API');
  });

  it('falls back to the status when there is no detail', () => {
    const error = new HttpErrorResponse({ status: 500, statusText: 'Internal Server Error' });
    expect(errorMessage(error)).toBe('The API answered 500 Internal Server Error.');
  });

  it('handles errors that are not HTTP errors', () => {
    expect(errorMessage(new Error('boom'))).toBe('Something went wrong.');
  });
});
