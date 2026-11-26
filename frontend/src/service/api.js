// api.js — Cliente HTTP del frontend hacia el API Gateway (http://localhost:8080/api).
//
// Qué hace este archivo:
//  - Es el ÚNICO lugar donde React conoce la URL del backend (el Gateway). Detrás hay 4 microservicios, pero React no lo sabe.
//  - Guarda el token de acceso (JWT) SOLO en memoria (variable), nunca en localStorage: así un script malicioso no lo puede robar.
//  - El token de renovación viaja en una cookie httpOnly que JavaScript no puede leer; por eso se usa credentials: 'include'.
//  - Si una petición responde 401 (token vencido), renueva la sesión UNA vez y reintenta sola.
//  - Exporta USAR_API: interruptor para trabajar con backend (true) o 100% local con localStorage (false, como en los tests).
//
// El interruptor viene de .env.development (VITE_USE_API=true). Los tests no lo activan, por eso siguen funcionando igual.

const BASE = (import.meta.env.VITE_API_URL || 'http://localhost:8080/api').replace(/\/$/, '');

export const USAR_API = import.meta.env.VITE_USE_API === 'true';

let accessToken = null; // JWT en memoria
let renovando = null; // promesa compartida para no renovar dos veces a la vez

// Error con el estado HTTP y los mensajes que manda el backend (campo "mensaje" y "campos").
export class ApiError extends Error {
  constructor(status, data) {
    super(data?.mensaje || data?.detail || `Error HTTP ${status}`);
    this.status = status;
    this.campos = data?.campos || {};
  }
}

// Lee la respuesta como JSON sin romperse si viene vacía o con texto plano.
async function datos(response) {
  const text = await response.text();
  try {
    return text ? JSON.parse(text) : null;
  } catch {
    return { mensaje: text || 'Respuesta inválida del servidor.' };
  }
}

export function limpiarToken() {
  accessToken = null;
}

// Pide un token nuevo usando la cookie de renovación (el navegador la envía solo).
export async function renovarSesion() {
  if (!renovando) {
    renovando = (async () => {
      const response = await fetch(`${BASE}/auth/refresh`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'X-Requested-With': 'GasExpress' },
      });
      const body = await datos(response);
      if (!response.ok) {
        accessToken = null;
        throw new ApiError(response.status, body);
      }
      accessToken = body.accessToken;
      return body;
    })().finally(() => {
      renovando = null;
    });
  }
  return renovando;
}

// Función general: api('/productos'), api('/ventas', { method: 'POST', body: {...}, headers: {...} })
export async function api(path, options = {}, reintentar = true) {
  const headers = { 'X-Requested-With': 'GasExpress', ...options.headers };
  if (options.body !== undefined) headers['Content-Type'] = 'application/json';
  // El token se adjunta en todo menos en las rutas /auth/ (salvo /auth/me).
  if (accessToken && (!path.startsWith('/auth/') || path === '/auth/me')) {
    headers.Authorization = `Bearer ${accessToken}`;
  }
  let response;
  try {
    response = await fetch(`${BASE}${path}`, {
      ...options,
      credentials: 'include',
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    });
  } catch {
    throw new Error('No se pudo conectar con el backend. Revisa que el Gateway esté iniciado (puerto 8080).');
  }
  if (response.status === 401 && reintentar && !path.startsWith('/auth/')) {
    try {
      await renovarSesion();
    } catch (error) {
      window.dispatchEvent(new Event('gasexpress:sesion-expirada'));
      throw error;
    }
    return api(path, options, false);
  }
  const body = await datos(response);
  if (!response.ok) throw new ApiError(response.status, body);
  if (path === '/auth/login') accessToken = body.accessToken;
  return body;
}

// ---- Funciones por tema (así las pantallas no arman URLs a mano) ----

export const listarProductos = () => api('/productos');

export const guardarProductoApi = (datosProducto, id) =>
  api(id == null ? '/productos' : `/productos/${id}`, {
    method: id == null ? 'POST' : 'PUT',
    body: {
      nombre: String(datosProducto.nombre).trim(),
      categoria: String(datosProducto.categoria).trim(),
      precio: Number(datosProducto.precio),
      stock: Number(datosProducto.stock),
      imagen: String(datosProducto.imagen).trim(),
      destacado: Boolean(datosProducto.destacado),
    },
  });

export const eliminarProductoApi = (id) => api(`/productos/${id}`, { method: 'DELETE' });

// Crea la venta. La Idempotency-Key (UUID) permite reintentar sin descontar el stock dos veces.
export const crearVentaApi = (items, direccion, clave) =>
  api('/ventas', {
    method: 'POST',
    headers: { 'Idempotency-Key': clave },
    body: { items: items.map((i) => ({ id: i.id, cantidad: i.cantidad })), direccion },
  });

export const listarVentasApi = () => api('/ventas');

// Cambia el estado de una venta (solo ADMIN): CONFIRMADO -> ENVIADO -> ENTREGADO.
export const cambiarEstadoVentaApi = (id, estado) =>
  api(`/ventas/${id}/estado`, { method: 'PUT', body: { estado } });

// ---- Usuarios (solo ADMIN) ----
export const listarUsuariosApi = () => api('/usuarios');
export const listarUsuariosDesactivadosApi = () => api('/usuarios/desactivados');
export const crearUsuarioApi = (u) =>
  api('/usuarios', { method: 'POST', body: { nombre: u.nombre.trim(), email: u.email.trim(), contrasena: u.contrasena, rol: u.rol } });
export const editarUsuarioApi = (id, u) =>
  api(`/usuarios/${id}`, { method: 'PUT', body: { nombre: u.nombre.trim(), email: u.email.trim(), rol: u.rol } });
export const eliminarUsuarioApi = (id) => api(`/usuarios/${id}`, { method: 'DELETE' });
export const reactivarUsuarioApi = (id) =>
  api(`/usuarios/${id}/reactivar`, { method: 'PUT' });

export const claveNueva = () => crypto.randomUUID();
