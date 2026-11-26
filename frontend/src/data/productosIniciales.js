// productosIniciales.js — Catálogo inicial (6 productos) que se usa en modo local, sin backend. Con el backend activo los productos vienen de la API.
export const productosIniciales = [
  {
  id: 1,
  nombre: 'Cilindro 2 Kg',
  categoria: 'Gas',
  precio: 4500,
  stock: 25,
  imagen: '/imagenes/gas2kg.jpg',
  destacado: false
},
  { id: 2, nombre: 'Cilindro 5 Kg', categoria: 'Gas', precio: 10000, stock: 0, imagen: '/imagenes/gas5kg.jpg', destacado: false },
  { id: 3, nombre: 'Cilindro 15 Kg', categoria: 'Gas', precio: 20550, stock: 24, imagen: '/imagenes/gas15kg.jpg', destacado: true },
  { id: 4, nombre: 'Cilindro 20 Kg', categoria: 'Gas', precio: 32000, stock: 2, imagen: '/imagenes/gas20kg.jpg', destacado: true },
  



  { id: 5, nombre: 'Regulador Universal', categoria: 'Accesorios', precio: 12990, stock: 40, imagen: '/imagenes/regulado.jpg', destacado: true },
  { id: 6, nombre: 'Manguera 1.5m', categoria: 'Accesorios', precio: 4990, stock: 50, imagen: '/imagenes/manguera.jpg', destacado: false },
  


];



