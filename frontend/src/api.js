export class ApiError extends Error {
  constructor(message, status = 0, code = '', fields = {}) {
    super(message); this.status = status; this.code = code; this.fields = fields;
  }
}

export function queryString(values = {}) {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(values)) {
    if (value !== '' && value !== null && value !== undefined) params.set(key, String(value));
  }
  const result = params.toString();
  return result ? '?' + result : '';
}

export async function request(path, { token, method = 'GET', body, signal, headers = {} } = {}) {
  let response;
  try {
    response = await fetch('/api/v1' + path, {
      method, signal, credentials: 'omit', cache: 'no-store',
      headers: { Accept: 'application/json', ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
        ...(token ? { Authorization: 'Bearer ' + token } : {}), ...headers },
      ...(body === undefined ? {} : { body: JSON.stringify(body) })
    });
  } catch (error) {
    if (error.name === 'AbortError') throw error;
    throw new ApiError('Cannot contact the server. Check that the Spring Boot backend is running on port 8084.');
  }
  const type = response.headers.get('content-type') || '';
  const data = type.includes('json') ? await response.json().catch(() => null) : null;
  if (!response.ok) {
    throw new ApiError(data?.message || (response.status >= 500 ? 'The server is unavailable. Try again shortly.' : 'Request failed. Please try again.'),
      response.status, data?.code, data?.fieldErrors || {});
  }
  if (response.status === 204) return null;
  if (data === null) throw new ApiError('Unexpected server response. Check the backend connection.', response.status);
  return data;
}
