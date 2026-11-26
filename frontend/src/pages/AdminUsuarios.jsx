// AdminUsuarios.jsx — Administración de cuentas (solo ADMIN): lista, crea, cambia el rol y desactiva usuarios usando /api/usuarios.
// El backend impide desactivar tu propia cuenta o al último administrador y muestra su mensaje si ocurre.
import { useCallback, useEffect, useState } from 'react';
import Container from 'react-bootstrap/Container';
import Table from 'react-bootstrap/Table';
import Button from 'react-bootstrap/Button';
import Form from 'react-bootstrap/Form';
import Row from 'react-bootstrap/Row';
import Col from 'react-bootstrap/Col';
import Alert from 'react-bootstrap/Alert';
import Badge from 'react-bootstrap/Badge';
import { useAuth } from '../context/AuthContext.jsx';
import {
  USAR_API,
  crearUsuarioApi,
  editarUsuarioApi,
  eliminarUsuarioApi,
  listarUsuariosApi,
  listarUsuariosDesactivadosApi,
  reactivarUsuarioApi,
} from '../service/api.js';

const VACIO = { nombre: '', email: '', contrasena: '', rol: 'CLIENTE' };

export default function AdminUsuarios() {
  const { sesion } = useAuth();
  const [usuarios, setUsuarios] = useState([]);
  const [mostrarDesactivados, setMostrarDesactivados] = useState(false);
  const [form, setForm] = useState(VACIO);
  const [errores, setErrores] = useState({});
  const [mensaje, setMensaje] = useState(null); // { texto, tipo }

  const cargar = useCallback(async () => {
  try {
    const lista = mostrarDesactivados
      ? await listarUsuariosDesactivadosApi()
      : await listarUsuariosApi();

    setUsuarios(lista);
  } catch (e) {
    setMensaje({ texto: e.message, tipo: 'danger' });
  }
}, [mostrarDesactivados]);

  useEffect(() => {
    if (USAR_API) cargar();
  }, [cargar]);

  function cambiar(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function crear(e) {
    e.preventDefault();
    try {
      await crearUsuarioApi(form);
      setForm(VACIO);
      setErrores({});
      setMensaje({ texto: 'Usuario creado.', tipo: 'success' });
      await cargar();
    } catch (err) {
      setErrores(err.campos || {});
      setMensaje({ texto: err.message, tipo: 'danger' });
    }
  }

  async function cambiarRol(u, rol) {
    try {
      await editarUsuarioApi(u.id, { nombre: u.nombre, email: u.email, rol });
      setMensaje({ texto: 'Rol actualizado (se cerraron sus sesiones).', tipo: 'success' });
      await cargar();
    } catch (err) {
      setMensaje({ texto: err.message, tipo: 'danger' });
    }
  }

  async function desactivar(u) {
    if (!window.confirm(`¿Desactivar la cuenta de ${u.nombre}?`)) return;
    try {
      await eliminarUsuarioApi(u.id);
      setMensaje({ texto: 'Cuenta desactivada.', tipo: 'warning' });
      await cargar();
    } catch (err) {
      setMensaje({ texto: err.message, tipo: 'danger' });
    }
  }
  async function reactivar(u) {
  if (!window.confirm(`¿Reactivar la cuenta de ${u.nombre}?`)) return;

  try {
    await reactivarUsuarioApi(u.id);
    setMensaje({ texto: 'Cuenta reactivada correctamente.', tipo: 'success' });
    await cargar();
  } catch (err) {
    setMensaje({ texto: err.message, tipo: 'danger' });
  }
}

  return (
    <Container as="section" className="py-4" aria-labelledby="titulo-usuarios">
      <h1 id="titulo-usuarios" className="h2 mb-3">Administración de usuarios</h1>
      {!USAR_API && <Alert variant="info">Esta sección necesita el backend activo (VITE_USE_API=true).</Alert>}
      {mensaje && <Alert variant={mensaje.tipo} dismissible onClose={() => setMensaje(null)}>{mensaje.texto}</Alert>}

      <Form onSubmit={crear} noValidate className="mb-4" aria-label="Crear usuario">
        <Row className="g-2">
          <Col md={3}>
            <Form.Label htmlFor="u-nombre">Nombre</Form.Label>
            <Form.Control id="u-nombre" name="nombre" value={form.nombre} onChange={cambiar} autoComplete="off" isInvalid={Boolean(errores.nombre)} />
            <Form.Control.Feedback type="invalid">{errores.nombre}</Form.Control.Feedback>
          </Col>
          <Col md={3}>
            <Form.Label htmlFor="u-email">Correo</Form.Label>
            <Form.Control id="u-email" type="email" name="email" value={form.email} onChange={cambiar} autoComplete="off" isInvalid={Boolean(errores.email)} />
            <Form.Control.Feedback type="invalid">{errores.email}</Form.Control.Feedback>
          </Col>
          <Col md={3}>
            <Form.Label htmlFor="u-pass">Contraseña</Form.Label>
            <Form.Control id="u-pass" type="password" name="contrasena" value={form.contrasena} onChange={cambiar} autoComplete="new-password" isInvalid={Boolean(errores.contrasena)} />
            <Form.Control.Feedback type="invalid">{errores.contrasena}</Form.Control.Feedback>
          </Col>
          <Col md={2}>
            <Form.Label htmlFor="u-rol">Rol</Form.Label>
            <Form.Select id="u-rol" name="rol" value={form.rol} onChange={cambiar}>
              <option value="CLIENTE">CLIENTE</option>
              <option value="ADMIN">ADMIN</option>
            </Form.Select>
          </Col>
          <Col md={1} className="d-flex align-items-end">
            <Button type="submit" disabled={!USAR_API}>Crear</Button>
          </Col>
        </Row>
      </Form>
      <div className="d-flex gap-2 mb-3">
  <Button
    variant={!mostrarDesactivados ? 'primary' : 'outline-primary'}
    onClick={() => setMostrarDesactivados(false)}
  >
    Usuarios activos
  </Button>

  <Button
    variant={mostrarDesactivados ? 'primary' : 'outline-primary'}
    onClick={() => setMostrarDesactivados(true)}
  >
    Usuarios desactivados
  </Button>
</div>

      <Table responsive striped hover>
        <thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Acciones</th></tr></thead>
        <tbody>
          {usuarios.map((u) => (
            <tr key={u.id}>
              <td>{u.nombre}{String(u.id) === String(sesion?.id) && <Badge bg="secondary" className="ms-2">tú</Badge>}</td>
              <td>{u.email}</td>
              <td>
  {mostrarDesactivados ? (
    <Badge bg="secondary">Desactivado</Badge>
  ) : (
    <Form.Select
      size="sm"
      aria-label={`Rol de ${u.nombre}`}
      value={u.rol}
      onChange={(e) => cambiarRol(u, e.target.value)}
    >
      <option value="CLIENTE">CLIENTE</option>
      <option value="ADMIN">ADMIN</option>
    </Form.Select>
  )}
</td>
              <td>
  {mostrarDesactivados ? (
    <Button
      size="sm"
      variant="outline-success"
      onClick={() => reactivar(u)}
    >
      Reactivar
    </Button>
  ) : (
    <Button
      size="sm"
      variant="outline-danger"
      onClick={() => desactivar(u)}
    >
      Desactivar
    </Button>
  )}
</td>
            </tr>
          ))}
        </tbody>
      </Table>
    </Container>
  );
}
