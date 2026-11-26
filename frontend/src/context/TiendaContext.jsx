// TiendaContext.jsx — Contexto global de la tienda: productos, carrito y avisos. Usa el reducer (tiendaReducer) y, con backend, carga/guarda por la API.
import { createContext, useCallback, useContext, useEffect, useReducer, useState } from 'react';
import { productosIniciales } from '../data/productosIniciales.js';
import { cargarEstado, guardarEstado } from '../service/storage.js';
import { tiendaReducer } from '../store/tiendaReducer.js';
import { USAR_API, listarProductos } from '../service/api.js';

const TiendaContext = createContext(null);

export function TiendaProvider({ children }) {
  // useReducer(reducer, argInicial, funcionQueArmaElEstadoInicial)
  // El 3er argumento se ejecuta UNA sola vez, al montar, para leer localStorage.
  const [estado, dispatch] = useReducer(tiendaReducer, null, () => cargarEstado(productosIniciales));
  const [errorGuardado, setErrorGuardado] = useState(false);

  // Cada vez que "estado" cambia (por cualquier dispatch), lo guardamos en localStorage.
  useEffect(() => {
    setErrorGuardado(!guardarEstado(estado));
  }, [estado]);

  // Modo backend: baja el catálogo desde el Gateway (GET /api/productos). Si falla, se queda con lo que había.
  const recargarProductos = useCallback(async () => {
    if (!USAR_API) return;
    try {
      const productos = await listarProductos();
      dispatch({ type: 'CARGAR_PRODUCTOS', productos });
    } catch {
      dispatch({ type: 'AVISO', texto: 'No se pudo cargar el catálogo desde el servidor.', tipo: 'warning' });
    }
  }, []);

  // Al abrir la app, carga el catálogo real una sola vez.
  useEffect(() => {
    recargarProductos();
  }, [recargarProductos]);

  return (
    <TiendaContext.Provider value={{ estado, dispatch, errorGuardado, recargarProductos }}>
      {children}
    </TiendaContext.Provider>
  );
}

// Hook para que cualquier componente lea/modifique el estado compartido
export function useTienda() {
  const contexto = useContext(TiendaContext);
  if (!contexto) throw new Error('useTienda debe usarse dentro de TiendaProvider.');
  return contexto;
}
