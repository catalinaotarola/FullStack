// Admin.jsx — Panel de administración (solo rol ADMIN): crea, edita y elimina productos; con backend usa la API REST protegida con JWT.
import { useState } from 'react';
import Container from 'react-bootstrap/Container';
import Row from 'react-bootstrap/Row';
import Col from 'react-bootstrap/Col';
import Card from 'react-bootstrap/Card';
import Button from 'react-bootstrap/Button';
import Badge from 'react-bootstrap/Badge';
import Table from 'react-bootstrap/Table';
import ProductoModal from '../components/ProductoModal.jsx';
import ConfirmarModal from '../components/ConfirmarModal.jsx';
import { precioCLP, estadoStock } from '../utils/formatos.js';
import { useTienda } from '../context/TiendaContext.jsx';
import { USAR_API, eliminarProductoApi, guardarProductoApi } from '../service/api.js';

export default function Admin() {
  const { estado, dispatch, recargarProductos } = useTienda();
  const [modal, setModal] = useState(false);
  const [editando, setEditando] = useState(null);
  const [eliminando, setEliminando] = useState(null);
  const productos = estado.productos;

  function crear() { setEditando(null); setModal(true); }
  function editar(producto) { setEditando(producto); setModal(true); }
  // Modo backend: primero se guarda/elimina en el microservicio de Productos y luego se recarga el catálogo.
  // Si el servidor rechaza (por ejemplo 409 nombre repetido o 403 sin permiso), se muestra su mensaje.
  async function guardar(datos, id) {
    if (USAR_API) {
      try {
        // El formulario no tiene el campo "destacado": al editar se conserva el valor que ya tenía el producto.
        const previo = productos.find((p) => p.id === id);
        await guardarProductoApi({ ...datos, destacado: previo?.destacado ?? false }, id);
        await recargarProductos();
        dispatch({ type: 'AVISO', texto: id == null ? 'Producto creado.' : 'Producto actualizado.', tipo: 'success' });
      } catch (error) {
        dispatch({ type: 'AVISO', texto: error.message, tipo: 'danger' });
      }
    } else {
      dispatch({ type: 'GUARDAR_PRODUCTO', datos, id });
    }
    setModal(false);
  }
  async function confirmarEliminar() {
    if (USAR_API) {
      try {
        await eliminarProductoApi(eliminando.id);
        await recargarProductos();
        dispatch({ type: 'AVISO', texto: 'Producto eliminado.', tipo: 'warning' });
      } catch (error) {
        dispatch({ type: 'AVISO', texto: error.message, tipo: 'danger' });
      }
    } else {
      dispatch({ type: 'ELIMINAR_PRODUCTO', id: eliminando.id });
    }
    setEliminando(null);
  }

  const resumen = [
    { titulo: 'Productos', valor: productos.length },
    { titulo: 'Unidades de stock', valor: productos.reduce((t, p) => t + p.stock, 0) },
    { titulo: 'Categorías', valor: new Set(productos.map((p) => p.categoria)).size },
  ];

  return (
    <Container as="section" className="py-4">
      <h1>Administración de productos</h1>
      <Row className="g-3 mb-4">
        {resumen.map((r) => (
          <Col sm={4} key={r.titulo}>
            <Card><Card.Body>
              <h2 className="h6">{r.titulo}</h2>
              <strong className="fs-3">{r.valor}</strong>
            </Card.Body></Card>
          </Col>
        ))}
      </Row>
      <Button className="mb-3" onClick={crear}>+ Nuevo producto</Button>
      <Table responsive striped hover>
        <thead>
          <tr>{['ID', 'Producto', 'Categoría', 'Precio', 'Stock', 'Estado', 'Acciones'].map((c) => <th key={c}>{c}</th>)}</tr>
        </thead>
        <tbody>
          {productos.length ? productos.map((p) => {
            const stock = estadoStock(p.stock);
            return (
              <tr key={p.id}>
                <td>{p.id}</td>
                <td><img className="rounded me-2" src={p.imagen} alt="" width={32} height={32} style={{ objectFit: 'cover' }} />{p.nombre}</td>
                <td>{p.categoria}</td>
                <td>{precioCLP(p.precio)}</td>
                <td>{p.stock}</td>
                <td><Badge bg={stock.variante}>{stock.texto}</Badge></td>
                <td className="text-nowrap">
                  <Button size="sm" variant="warning" onClick={() => editar(p)}>Editar</Button>{' '}
                  <Button size="sm" variant="danger" onClick={() => setEliminando(p)}>Eliminar</Button>
                </td>
              </tr>
            );
          }) : <tr><td colSpan={7}>No hay productos registrados.</td></tr>}
        </tbody>
      </Table>
      {modal && (
        <ProductoModal producto={editando} productos={productos} guardar={guardar} cerrar={() => setModal(false)} />
      )}
      <ConfirmarModal
        abierto={eliminando !== null}
        titulo="Eliminar producto"
        confirmar={confirmarEliminar}
        cancelar={() => setEliminando(null)}
      >
        ¿Eliminar {eliminando?.nombre}? También se retirará del carrito si está agregado.
      </ConfirmarModal>
    </Container>
  );
}
