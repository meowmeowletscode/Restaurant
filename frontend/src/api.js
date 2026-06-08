const API = '/api';

async function request(path, options = {}) {
  const res = await fetch(`${API}${path}`, {
    headers: { 'Content-Type': 'application/json', ...options.headers },
    ...options,
  });
  if (res.status === 204) return null;
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || res.statusText);
  return data;
}

export const api = {
  health: () => request('/health'),
  tables: () => request('/tables'),
  menu: () => request('/menu'),
  openOrder: (tableId) => request(`/tables/${tableId}/orders`, { method: 'POST' }),
  getOrder: (orderId) => request(`/orders/${orderId}`),
  addItems: (orderId, items) => request(`/orders/${orderId}/items`, { method: 'POST', body: JSON.stringify(items) }),
  updateItemQty: (orderId, itemId, quantity) =>
    request(`/orders/${orderId}/items/${itemId}/quantity`, { method: 'POST', body: JSON.stringify({ quantity }) }),
  removeItem: (orderId, itemId) => request(`/orders/${orderId}/items/${itemId}`, { method: 'DELETE' }),
  cancelOrder: (orderId) => request(`/orders/${orderId}`, { method: 'DELETE' }),
  updateStatus: (orderId, status) => request(`/orders/${orderId}/status`, { method: 'POST', body: JSON.stringify({ status }) }),
  pay: (orderId, body) => request(`/orders/${orderId}/payments`, { method: 'POST', body: JSON.stringify(body) }),
  parseOrder: (tableId, freeText) => request('/ai/parse-order', { method: 'POST', body: JSON.stringify({ tableId, freeText }) }),
  adminCategories: () => request('/admin/categories'),
  createCategory: (body) => request('/admin/categories', { method: 'POST', body: JSON.stringify(body) }),
  updateCategory: (id, body) => request(`/admin/categories/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  deleteCategory: (id) => request(`/admin/categories/${id}/delete`, { method: 'POST' }),
  adminMenu: () => request('/admin/menu'),
  createMenuItem: (body) => request('/admin/menu', { method: 'POST', body: JSON.stringify(body) }),
  updateMenuItem: (id, body) => request(`/admin/menu/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  deactivateMenuItem: (id) => request(`/admin/menu/${id}`, { method: 'DELETE' }),
};
