// RutaSesion.jsx — "Guardia" de rutas que exigen haber iniciado sesión (cualquier rol), por ejemplo /pedidos. Si no hay sesión, redirige a /login.
// Mientras se recupera la sesión al recargar la página, espera ("Cargando…") en vez de redirigir antes de tiempo.
import { Navigate, Outlet, useLocation } from 'react-router';
import { useAuth } from '../context/AuthContext.jsx';

export default function RutaSesion() {
  const { sesion, cargando } = useAuth();
  const location = useLocation();
  if (cargando) return <p role="status" className="container py-5">Cargando…</p>;
  return sesion
    ? <Outlet />
    : <Navigate to="/login" replace state={{ desde: location.pathname }} />;
}
