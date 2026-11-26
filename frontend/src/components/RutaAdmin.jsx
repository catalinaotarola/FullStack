import { Navigate, Outlet, useLocation } from 'react-router';
import { useAuth } from '../context/AuthContext.jsx';

// "Guardia" de la ruta /admin:
//  - Mientras se recupera la sesión (recarga de página) no decide nada todavía: muestra "Cargando…".
//  - Sin sesión: redirige a /login guardando la ruta que se quería visitar, para volver ahí después.
//  - Con sesión pero SIN rol ADMIN (un cliente): lo manda al inicio. No a /login, porque ya inició sesión
//    y Login lo devolvería a /admin (eso provocaba un bucle de redirecciones).
export default function RutaAdmin() {
  const { sesion, cargando } = useAuth();
  const location = useLocation();
  if (cargando) return <p role="status" className="container py-5">Cargando…</p>;
  if (!sesion) return <Navigate to="/login" replace state={{ desde: location.pathname }} />;
  return sesion.esAdmin ? <Outlet /> : <Navigate to="/" replace />;
}
