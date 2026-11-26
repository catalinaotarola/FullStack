// Pedidos.jsx — "Mis pedidos": el cliente ve sus compras; el ADMIN ve todas y puede avanzar su estado (CONFIRMADO -> ENVIADO -> ENTREGADO).
// Solo funciona con el backend activo (usa GET /api/ventas y PUT /api/ventas/{id}/estado).
import { useCallback, useEffect, useState } from 'react';
import Container from 'react-bootstrap/Container';
import Table from 'react-bootstrap/Table';
import Badge from 'react-bootstrap/Badge';
import Button from 'react-bootstrap/Button';
import Alert from 'react-bootstrap/Alert';
import { useAuth } from '../context/AuthContext.jsx';
import { precioCLP } from '../utils/formatos.js';
import { USAR_API, cambiarEstadoVentaApi, listarVentasApi } from '../service/api.js';

const COLOR = { PENDIENTE: 'secondary', CONFIRMADO: 'primary', ENVIADO: 'info', ENTREGADO: 'success', RECHAZADO: 'danger' };
const SIGUIENTE = { CONFIRMADO: 'ENVIADO', ENVIADO: 'ENTREGADO' };

export default function Pedidos() {
  const { sesion } = useAuth();
  const [ventas, setVentas] = useState([]);
  const [error, setError] = useState('');
  const [cargando, setCargando] = useState(USAR_API);

  const cargar = useCallback(async () => {
    try {
      setVentas(await listarVentasApi());
      setError('');
    } catch (e) {
      setError(e.message);
    } finally {
      setCargando(false);
    }
  }, []);

  useEffect(() => {
    if (USAR_API) cargar();
  }, [cargar]);

  async function avanzar(venta) {
    try {
      await cambiarEstadoVentaApi(venta.id, SIGUIENTE[venta.estado]);
      await cargar();
    } catch (e) {
      setError(e.message);
    }
  }

  return (
    <Container as="section" className="py-4" aria-labelledby="titulo-pedidos">
      <h1 id="titulo-pedidos" className="h2 mb-3">{sesion?.esAdmin ? 'Todos los pedidos' : 'Mis pedidos'}</h1>
      {!USAR_API && <Alert variant="info">Esta sección necesita el backend activo (VITE_USE_API=true).</Alert>}
      {error && <Alert variant="danger">{error}</Alert>}
      {cargando && <p role="status">Cargando pedidos…</p>}
      {USAR_API && !cargando && ventas.length === 0 && !error && <p>Aún no hay pedidos.</p>}
      {ventas.length > 0 && (
        <Table responsive striped hover>
          <thead>
            <tr>
              <th>Fecha</th><th>Productos</th><th>Dirección</th><th>Total</th><th>Estado</th>
              {sesion?.esAdmin && <th>Acción</th>}
            </tr>
          </thead>
          <tbody>
            {ventas.map((v) => (
              <tr key={v.id}>
                <td>{new Date(v.creado).toLocaleString('es-CL')}</td>
                <td>{v.items.map((i) => `${i.cantidad} × ${i.nombre}`).join(', ') || '—'}</td>
                <td>{v.direccion || '—'}</td>
                <td>{precioCLP(Number(v.total))}</td>
                <td><Badge bg={COLOR[v.estado] || 'secondary'}>{v.estado}</Badge></td>
                {sesion?.esAdmin && (
                  <td>
                    {SIGUIENTE[v.estado]
                      ? <Button size="sm" onClick={() => avanzar(v)}>Marcar {SIGUIENTE[v.estado].toLowerCase()}</Button>
                      : '—'}
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </Table>
      )}
    </Container>
  );
}
