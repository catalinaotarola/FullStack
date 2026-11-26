import { createContext, useContext, useEffect, useState } from 'react';
import { useTienda } from './TiendaContext.jsx';
import { diagnosticarEmail, validarPassword } from '../utils/validaciones.js';
import { USAR_API, api, limpiarToken, renovarSesion } from '../service/api.js';

// AuthContext.jsx — Sesión del usuario. Tiene DOS modos (se elige con VITE_USE_API):
//  - Modo local (tests): cuentas en localStorage, como antes.
//  - Modo backend: login/registro/logout contra el microservicio de Seguridad (vía Gateway). El token JWT queda en
//    memoria (api.js) y la sesión se recupera al recargar la página gracias a la cookie httpOnly de renovación.

const AuthContext = createContext(null);

// El backend devuelve { id, usuario, nombre, email, rol }. La interfaz usa sesion.esAdmin y sesion.nombre.
function aSesion(u) {
  return { id: u.id, nombre: u.nombre, email: u.email, rol: u.rol, esAdmin: u.rol === 'ADMIN' };
}

export function AuthProvider({ children }) {
  // AuthProvider usa useTienda() por dentro -> por eso en App.jsx debe ir
  // ANIDADO dentro de <TiendaProvider>, nunca al revés.
  const { estado, dispatch } = useTienda();
  const [sesion, setSesion] = useState(null);
  // "cargando" = true mientras, al abrir o recargar la página, se intenta recuperar la sesión con la cookie.
  // Las rutas protegidas (RutaAdmin/RutaSesion) esperan a que termine para no redirigir antes de tiempo.
  const [cargando, setCargando] = useState(USAR_API);

  // Modo backend: al abrir la app intenta recuperar la sesión con la cookie de renovación; si el token
  // vence y no se puede renovar, api.js avisa con un evento y se cierra la sesión.
  useEffect(() => {
    if (!USAR_API) return undefined;
    renovarSesion()
      .then((b) => setSesion(aSesion(b.usuario)))
      .catch(() => {})
      .finally(() => setCargando(false));
    const alExpirar = () => setSesion(null);
    window.addEventListener('gasexpress:sesion-expirada', alExpirar);
    return () => window.removeEventListener('gasexpress:sesion-expirada', alExpirar);
  }, []);

  // Devuelve un objeto { ok, error } (en modo backend, una promesa que lo entrega).
  function registrar({ nombre, email, password }) {
    const errorEmail = diagnosticarEmail(email);
    if (errorEmail) return { ok: false, error: errorEmail };
    if (!validarPassword(password)) {
      return { ok: false, error: 'La contraseña debe tener 6+ caracteres, una mayúscula, un número y un símbolo.' };
    }
    if (USAR_API) {
      return api('/auth/registro', {
        method: 'POST',
        body: { nombre: nombre.trim(), email: email.trim(), contrasena: password },
      })
        .then(() => ({ ok: true }))
        .catch((e) => ({ ok: false, error: e.message }));
    }
    const yaExiste = estado.usuarios.some((u) => u.email.toLowerCase() === email.trim().toLowerCase());
    if (yaExiste) return { ok: false, error: 'Ya existe una cuenta con este correo.' };

    dispatch({
      type: 'GUARDAR_USUARIO',
      usuario: { id: Date.now(), nombre: nombre.trim(), email: email.trim(), password, esAdmin: false },
    });
    return { ok: true };
  }

  // Devuelve true/false (en modo backend, una promesa). Si el backend no responde, lanza el error para mostrarlo.
  function ingresar(email, password) {
    if (USAR_API) {
      return api('/auth/login', { method: 'POST', body: { usuario: email.trim(), contrasena: password } })
        .then((b) => {
          setSesion(aSesion(b.usuario));
          return true;
        })
        .catch((e) => {
          if (e.status === 401) return false;
          throw e;
        });
    }
    const usuario = estado.usuarios.find(
      (u) => u.email.toLowerCase() === email.trim().toLowerCase() && u.password === password,
    );
    if (!usuario) return false;
    setSesion(usuario);
    return true;
  }

  function cerrarSesion() {
    if (USAR_API) {
      api('/auth/logout', { method: 'POST' }).catch(() => {});
      limpiarToken();
    }
    setSesion(null);
  }

  return (
    <AuthContext.Provider value={{ sesion, cargando, ingresar, registrar, cerrarSesion }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const contexto = useContext(AuthContext);
  if (!contexto) throw new Error('useAuth debe usarse dentro de AuthProvider.');
  return contexto;
}
