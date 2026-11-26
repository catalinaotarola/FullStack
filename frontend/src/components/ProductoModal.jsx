// ProductoModal.jsx — Ventana (modal) del formulario de administrador para crear/editar un producto, con validaciones y sugerencias (datalist) de categoría.
import { useState } from 'react';
import Modal from 'react-bootstrap/Modal';
import Form from 'react-bootstrap/Form';
import Button from 'react-bootstrap/Button';
import { validarProducto } from '../utils/validaciones.js';

const vacio = { nombre: '', categoria: '', precio: '', stock: '', imagen: '' };
const campos = [
  { clave: 'nombre', etiqueta: 'Nombre del producto', tipo: 'text' },
  { clave: 'categoria', etiqueta: 'Categoría', tipo: 'text' },
  { clave: 'precio', etiqueta: 'Precio', tipo: 'number' },
  { clave: 'stock', etiqueta: 'Stock', tipo: 'number' },
  { clave: 'imagen', etiqueta: 'URL de imagen', tipo: 'url' },
];

// producto === null -> modo "crear". producto con datos -> modo "editar".
export default function ProductoModal({ producto, productos, guardar, cerrar }) {
  const [form, setForm] = useState(
    producto
      ? { nombre: producto.nombre, categoria: producto.categoria, precio: String(producto.precio), stock: String(producto.stock), imagen: producto.imagen }
      : vacio,
  );
  const [errores, setErrores] = useState({});

  function enviar(evento) {
    evento.preventDefault();
    const nuevos = validarProducto(form, productos, producto?.id ?? null);
    setErrores(nuevos);
    if (!Object.keys(nuevos).length) guardar(form, producto?.id ?? null);
  }

  return (
    <Modal show onHide={cerrar} centered>
      <Modal.Header closeButton><Modal.Title>{producto ? 'Editar producto' : 'Nuevo producto'}</Modal.Title></Modal.Header>
      <Form onSubmit={enviar} noValidate>
        <Modal.Body>
          {campos.map(({ clave, etiqueta, tipo }) => (
            <Form.Group className="mb-3" key={clave} controlId={`producto-${clave}`}>
              <Form.Label>{etiqueta}</Form.Label>
              <Form.Control
                type={tipo}
                list={clave === 'categoria' ? 'categorias-sugeridas' : undefined}
                autoComplete="off"
                value={form[clave]}
                min={clave === 'stock' ? 0 : undefined}
                onChange={(e) => setForm((actual) => ({ ...actual, [clave]: e.target.value }))}
                isInvalid={Boolean(errores[clave])}
              />
              <Form.Control.Feedback type="invalid">{errores[clave]}</Form.Control.Feedback>
            </Form.Group>
          ))}
          {/* Sugerencias de categoría para el campo "Categoría" */}
          <datalist id="categorias-sugeridas">
            <option value="Gas" />
            <option value="Accesorios" />
          </datalist>
        </Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" type="button" onClick={cerrar}>Cancelar</Button>
          <Button type="submit">Guardar producto</Button>
        </Modal.Footer>
      </Form>
    </Modal>
  );
}
