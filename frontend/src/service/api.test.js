// api.test.js — Pruebas unitarias del cliente HTTP (src/service/api.js), SIN backend real.
//
// Qué hace este archivo:
//  - Reemplaza "fetch" por una función falsa (vi.fn) para controlar lo que "responde el servidor".
//  - Comprueba las reglas clave del cliente: URL base del Gateway, cabecera X-Requested-With, token JWT en
//    memoria (Authorization: Bearer), renovación automática ante un 401, manejo de errores (ApiError) y que las
//    funciones por tema (productos y ventas) arman bien el cuerpo y la Idempotency-Key.
//  - Ejecutar con: npm run test:run

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  ApiError,
  api,
  claveNueva,
  cambiarEstadoVentaApi,
  crearUsuarioApi,
  crearVentaApi,
  eliminarUsuarioApi,
  eliminarProductoApi,
  guardarProductoApi,
  limpiarToken,
  listarProductos,
  renovarSesion,
} from './api.js';

// Fabrica una respuesta falsa parecida a la de fetch.
function respuesta(status, cuerpo) {
  return {
    ok: status >= 200 && status < 300,
    status,
    text: () => Promise.resolve(cuerpo === undefined ? '' : JSON.stringify(cuerpo)),
  };
}

describe('api.js (cliente HTTP hacia el Gateway)', () => {
  let fetchFalso;

  beforeEach(() => {
    limpiarToken();
    fetchFalso = vi.fn();
    vi.stubGlobal('fetch', fetchFalso);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('llama al Gateway (puerto 8080) con la ruta pedida y la cabecera X-Requested-With', async () => {
    fetchFalso.mockResolvedValueOnce(respuesta(200, [{ id: 1 }]));
    const datos = await listarProductos();
    expect(datos).toEqual([{ id: 1 }]);
    const [url, opciones] = fetchFalso.mock.calls[0];
    expect(url).toBe('http://localhost:8080/api/productos');
    expect(opciones.headers['X-Requested-With']).toBe('GasExpress');
    expect(opciones.credentials).toBe('include'); // necesario para enviar la cookie de renovación
  });

  it('guarda el token del login en memoria y lo envía como Bearer en las peticiones siguientes', async () => {
    fetchFalso.mockResolvedValueOnce(respuesta(200, { accessToken: 'TOKEN-1', usuario: { id: 1 } }));
    await api('/auth/login', { method: 'POST', body: { usuario: 'a', contrasena: 'b' } });
    fetchFalso.mockResolvedValueOnce(respuesta(200, []));
    await api('/ventas');
    expect(fetchFalso.mock.calls[1][1].headers.Authorization).toBe('Bearer TOKEN-1');
  });

  it('no envía el token a las rutas /auth/ (login, registro, refresh)', async () => {
    fetchFalso.mockResolvedValueOnce(respuesta(200, { accessToken: 'T' }));
    await api('/auth/login', { method: 'POST', body: {} });
    fetchFalso.mockResolvedValueOnce(respuesta(201, {}));
    await api('/auth/registro', { method: 'POST', body: {} });
    expect(fetchFalso.mock.calls[1][1].headers.Authorization).toBeUndefined();
  });

  it('envía el cuerpo como JSON con Content-Type correcto', async () => {
    fetchFalso.mockResolvedValueOnce(respuesta(201, {}));
    await api('/productos', { method: 'POST', body: { nombre: 'Gas' } });
    const opciones = fetchFalso.mock.calls[0][1];
    expect(opciones.headers['Content-Type']).toBe('application/json');
    expect(opciones.body).toBe(JSON.stringify({ nombre: 'Gas' }));
  });

  it('ante un 401 renueva la sesión una vez y reintenta la petición con el token nuevo', async () => {
    fetchFalso
      .mockResolvedValueOnce(respuesta(401, { mensaje: 'Token vencido' })) // 1) petición original
      .mockResolvedValueOnce(respuesta(200, { accessToken: 'TOKEN-NUEVO', usuario: { id: 1 } })) // 2) refresh
      .mockResolvedValueOnce(respuesta(200, [{ id: 9 }])); // 3) reintento
    const datos = await api('/ventas');
    expect(datos).toEqual([{ id: 9 }]);
    expect(fetchFalso).toHaveBeenCalledTimes(3);
    expect(fetchFalso.mock.calls[1][0]).toContain('/auth/refresh');
    expect(fetchFalso.mock.calls[2][1].headers.Authorization).toBe('Bearer TOKEN-NUEVO');
  });

  it('si la renovación falla avisa con el evento "gasexpress:sesion-expirada" y lanza el error', async () => {
    const aviso = vi.fn();
    window.addEventListener('gasexpress:sesion-expirada', aviso);
    fetchFalso
      .mockResolvedValueOnce(respuesta(401, { mensaje: 'Token vencido' }))
      .mockResolvedValueOnce(respuesta(401, { mensaje: 'La sesión expiró.' }));
    await expect(api('/ventas')).rejects.toBeInstanceOf(ApiError);
    expect(aviso).toHaveBeenCalledTimes(1);
    window.removeEventListener('gasexpress:sesion-expirada', aviso);
  });

  it('convierte una respuesta de error en ApiError con el mensaje y los campos del backend', async () => {
    fetchFalso.mockResolvedValueOnce(
      respuesta(400, { mensaje: 'Revisa los campos del formulario.', campos: { nombre: 'Muy corto' } }),
    );
    await expect(api('/productos', { method: 'POST', body: {} })).rejects.toMatchObject({
      status: 400,
      message: 'Revisa los campos del formulario.',
      campos: { nombre: 'Muy corto' },
    });
  });

  it('si el backend no responde lanza un mensaje claro sobre el Gateway', async () => {
    fetchFalso.mockRejectedValueOnce(new TypeError('Failed to fetch'));
    await expect(api('/productos')).rejects.toThrow(/No se pudo conectar con el backend/);
  });

  it('renovarSesion usa POST /auth/refresh y devuelve el cuerpo con el token', async () => {
    fetchFalso.mockResolvedValueOnce(respuesta(200, { accessToken: 'R', usuario: { id: 2 } }));
    const cuerpo = await renovarSesion();
    expect(cuerpo.accessToken).toBe('R');
    const [url, opciones] = fetchFalso.mock.calls[0];
    expect(url).toBe('http://localhost:8080/api/auth/refresh');
    expect(opciones.method).toBe('POST');
  });

  it('guardarProductoApi crea con POST y edita con PUT, convirtiendo precio y stock a número', async () => {
    fetchFalso.mockResolvedValue(respuesta(200, { id: 7 }));
    const form = { nombre: ' Regulador ', categoria: 'Accesorios', precio: '12990', stock: '5', imagen: '/imagenes/r.jpg' };
    await guardarProductoApi(form, null);
    await guardarProductoApi(form, 7);
    const [urlCrear, crear] = fetchFalso.mock.calls[0];
    const [urlEditar, editar] = fetchFalso.mock.calls[1];
    expect(urlCrear).toMatch(/\/productos$/);
    expect(crear.method).toBe('POST');
    expect(urlEditar).toMatch(/\/productos\/7$/);
    expect(editar.method).toBe('PUT');
    expect(JSON.parse(crear.body)).toMatchObject({ nombre: 'Regulador', precio: 12990, stock: 5, destacado: false });
  });

  it('eliminarProductoApi usa DELETE sobre /productos/{id}', async () => {
    fetchFalso.mockResolvedValueOnce(respuesta(204));
    await eliminarProductoApi(3);
    const [url, opciones] = fetchFalso.mock.calls[0];
    expect(url).toMatch(/\/productos\/3$/);
    expect(opciones.method).toBe('DELETE');
  });

  it('crearVentaApi envía la Idempotency-Key y solo id/cantidad de cada ítem', async () => {
    fetchFalso.mockResolvedValueOnce(respuesta(201, { id: 'v1' }));
    const items = [{ id: 3, cantidad: 2, nombre: 'Cilindro', precio: 20550 }];
    await crearVentaApi(items, 'Av. Siempre Viva 742', 'clave-123');
    const opciones = fetchFalso.mock.calls[0][1];
    expect(opciones.headers['Idempotency-Key']).toBe('clave-123');
    expect(JSON.parse(opciones.body)).toEqual({ items: [{ id: 3, cantidad: 2 }], direccion: 'Av. Siempre Viva 742' });
  });

  it('cambiarEstadoVentaApi usa PUT /ventas/{id}/estado con el estado nuevo', async () => {
    fetchFalso.mockResolvedValueOnce(respuesta(200, { id: 'v1', estado: 'ENVIADO' }));
    await cambiarEstadoVentaApi('v1', 'ENVIADO');
    const [url, opciones] = fetchFalso.mock.calls[0];
    expect(url).toMatch(/\/ventas\/v1\/estado$/);
    expect(opciones.method).toBe('PUT');
    expect(JSON.parse(opciones.body)).toEqual({ estado: 'ENVIADO' });
  });

  it('crearUsuarioApi y eliminarUsuarioApi usan /usuarios con POST y DELETE', async () => {
    fetchFalso.mockResolvedValueOnce(respuesta(201, { id: 5 })).mockResolvedValueOnce(respuesta(204));
    await crearUsuarioApi({ nombre: ' Ana ', email: 'ana@mail.cl', contrasena: 'Clave1!', rol: 'CLIENTE' });
    await eliminarUsuarioApi(5);
    expect(fetchFalso.mock.calls[0][1].method).toBe('POST');
    expect(JSON.parse(fetchFalso.mock.calls[0][1].body).nombre).toBe('Ana');
    expect(fetchFalso.mock.calls[1][0]).toMatch(/\/usuarios\/5$/);
    expect(fetchFalso.mock.calls[1][1].method).toBe('DELETE');
  });

  it('claveNueva genera un UUID distinto cada vez', () => {
    const a = claveNueva();
    const b = claveNueva();
    expect(a).toMatch(/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/);
    expect(a).not.toBe(b);
  });
});
