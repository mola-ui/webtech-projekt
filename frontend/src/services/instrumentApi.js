const RAW_BASE_URL =
  import.meta.env.VITE_BACKEND_BASE_URL ||
  import.meta.env.VITE_API_URL ||
  'http://localhost:8080';

const BASE_URL = `${RAW_BASE_URL.replace(/\/+$/, '')}/api/instruments`;

async function handleResponse(response) {
  if (response.status === 204) {
    return null;
  }

  const contentType = response.headers.get('content-type') || '';
  const data = contentType.includes('application/json')
    ? await response.json()
    : await response.text();

  if (!response.ok) {
    const message =
      (typeof data === 'object' && data !== null && (data.message || data.error)) ||
      (typeof data === 'string' && data.trim()) ||
      `HTTP-Fehler ${response.status}`;
    throw new Error(message);
  }

  return data;
}

export async function fetchInstruments({ type = '', q = '', watchlistOnly = false } = {}) {
  const params = new URLSearchParams();
  if (type && type !== 'ALL') params.set('type', type);
  if (q && q.trim()) params.set('q', q.trim());
  if (watchlistOnly) params.set('watchlistOnly', 'true');

  const queryString = params.toString();
  const url = queryString ? `${BASE_URL}?${queryString}` : BASE_URL;

  const response = await fetch(url);
  return handleResponse(response);
}

export async function createInstrument(payload) {
  const response = await fetch(BASE_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });
  return handleResponse(response);
}

export async function updateInstrument(id, payload) {
  const response = await fetch(`${BASE_URL}/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });
  return handleResponse(response);
}

export async function toggleInstrumentWatchlist(id) {
  const response = await fetch(`${BASE_URL}/${id}/watchlist`, {
    method: 'PATCH',
  });
  return handleResponse(response);
}

export async function deleteInstrument(id) {
  const response = await fetch(`${BASE_URL}/${id}`, {
    method: 'DELETE',
  });
  return handleResponse(response);
}
