---
title: "Manual de Usuario — GasExpress"
lang: es
---

# 1. ¿Qué es GasExpress?
Una tienda en línea de cilindros de gas y accesorios. Puedes ver productos y comprar (pago simulado). El administrador gestiona catálogo, usuarios y estados de pedidos desde su panel.

# 2. Cómo abrir el sistema
**En la nube (versión entregada):** abre en el navegador la dirección pública de la EC2 (por ejemplo `https://3-92-180-55.sslip.io`). No hay que instalar nada. Las contraseñas iniciales del administrador y del cliente de prueba las entrega el equipo (están en el servidor, en el archivo `.env`).

**Modo local (desarrollo):**
1. Abre una terminal en `backend` y ejecuta `.\mvnw.cmd -DskipTests package` (solo la primera vez).
2. Ejecuta `.\iniciar-servicios.ps1` (abre 5 ventanas: seguridad, usuarios, productos, ventas y gateway). Espera a que cada una diga *Started*.
3. En otra terminal, en `frontend`: `npm install` (primera vez) y `npm run dev`.
4. Abre **http://localhost:5173** en el navegador.

Cuando el sistema esté en AWS, bastará con entrar a la dirección web entregada.

# 3. Cuentas de prueba
| Rol | Usuario | Contraseña |
|---|---|---|
| Administrador | admin@gasexpress.cl | Admin@123 (local) |
| Cliente | cliente@gasexpress.cl | Cliente@123 (local) |

En la nube las contraseñas iniciales son otras (generadas al desplegar).

# 4. Uso para cualquier visitante
- **Inicio:** presentación, productos destacados y video.
- **Productos:** catálogo; puedes filtrar por categoría y buscar por nombre.
- **Contacto:** completa nombre, correo, asunto (el campo sugiere opciones) y mensaje; los errores se muestran bajo cada campo.

![Figura 1. Página de inicio. En la barra superior están Inicio, Productos, Carrito, Contacto e Iniciar sesión.](img/manual/01_inicio.png)

![Figura 2. Catálogo de productos: buscador, filtro por categoría y precio máximo. Cada tarjeta muestra precio, estado de stock y el botón Agregar al carrito (o Sin stock si está agotado).](img/manual/02_catalogo.png)

# 5. Registrarse e iniciar sesión
1. Entra a **Ingresar**.
2. Para crear cuenta usa **Registro**: nombre, correo y contraseña (mínimo 6 caracteres con una mayúscula, un número y un símbolo).
3. Para entrar usa tu correo y contraseña. Si te equivocas verás un mensaje claro.
4. Tu sesión se mantiene aunque recargues la página. **Cerrar sesión** está en la barra superior.

![Figura 3. Pantalla Ingresar: a la izquierda Iniciar sesión y a la derecha Crear cuenta.](img/manual/03_ingresar_registro.png)

![Figura 4. Si el correo o la contraseña no son correctos, aparece el mensaje «Correo o contraseña incorrectos.» (no se indica cuál de los dos falló, por seguridad).](img/manual/04_error_login.png)

![Figura 5. Sesión iniciada como cliente: la barra superior muestra Pedidos y el botón Cerrar sesión con el nombre del usuario. El enlace Admin no aparece.](img/manual/05_sesion_cliente.png)

# 6. Comprar (cliente con sesión iniciada)
1. En **Productos** pulsa **Agregar** en lo que necesites.
2. Abre el **Carrito**: cambia cantidades con **+ / −** o quita productos.
3. Pulsa **Finalizar compra** y confirma. Te lleva al formulario de **Contacto/Pedido**, con el detalle ya escrito.
4. Completa nombre, correo y **dirección de despacho** y envía. El sistema calcula productos + envío ($1.400) y confirma la compra (pago simulado).
5. Si no hay stock suficiente, se te avisa y no se cobra nada.
6. Si se corta la conexión, puedes volver a enviar: **no se duplicará** el pedido ni se descontará dos veces el stock.

![Figura 6. Carrito: cantidades con + / −, botón Eliminar por producto, subtotal, envío simulado ($1.400) y total.](img/manual/06_carrito.png)

![Figura 7. Al pulsar Finalizar compra se pide confirmación antes de continuar.](img/manual/07_confirmar_compra.png)

![Figura 8. Formulario de pedido: el mensaje ya trae el detalle del carrito. Cada campo se valida y muestra un visto verde cuando es correcto.](img/manual/08_formulario_pedido.png)

![Figura 9. Compra confirmada: el carrito queda en 0 y aparece «¡Pedido confirmado!».](img/manual/09_compra_confirmada.png)

# 6b. Ver mis pedidos
Con sesión iniciada, el menú **Pedidos** muestra tus compras con su estado (Confirmado, Enviado, Entregado).

![Figura 10. Mis pedidos: fecha, productos, dirección, total y estado de cada compra del cliente.](img/manual/10_mis_pedidos.png)

# 7. Administrador
El enlace **Admin** solo aparece para administradores.

- **Panel de productos:** *Nuevo producto* (nombre único, categoría con sugerencias, precio, stock, imagen, destacado), *Editar* y *Eliminar* (pide confirmación).
- **Usuarios** (menú *Usuarios*): crear cuentas, cambiar el rol (se cierran sus sesiones) y desactivar.
- **Pedidos** (menú *Pedidos*): el administrador ve todos los pedidos y usa el botón *Marcar enviado / entregado*.
- No se puede desactivar tu propia cuenta ni al último administrador.

Si un cliente escribe `/admin` en la barra de direcciones, el sistema no le muestra el panel y lo devuelve a la página de **Inicio**. Si alguien sin sesión lo intenta, lo manda a **Ingresar**. Además, el backend rechaza cualquier acción de administrador hecha con una cuenta de cliente (error 403).

![Figura 11. Un cliente que intenta entrar a /admin es devuelto al Inicio: el panel de administración no se muestra.](img/manual/11_cliente_sin_acceso_admin.png)

![Figura 12. Panel de productos del administrador: resumen (productos, unidades de stock, categorías), botón + Nuevo producto y tabla con Editar y Eliminar.](img/manual/12_admin_productos.png)

![Figura 13. Formulario Nuevo producto: nombre, categoría, precio, stock y URL de imagen.](img/manual/13_nuevo_producto.png)

![Figura 14. Editar producto: el formulario se abre con los datos actuales.](img/manual/14_editar_producto.png)

![Figura 15. Eliminar producto pide confirmación antes de borrar.](img/manual/15_confirmar_eliminar.png)

![Figura 16. Administración de usuarios: crear cuentas (nombre, correo, contraseña y rol), cambiar el rol y desactivar. Pestañas Usuarios activos / desactivados.](img/manual/16_admin_usuarios.png)

![Figura 17. Todos los pedidos (vista del administrador): botón para avanzar el estado (Marcar enviado / Marcar entregado).](img/manual/17_admin_pedidos.png)

# 8. Problemas frecuentes
| Síntoma | Qué hacer |
|---|---|
| "No se pudo conectar con el backend" | Verifica que las 5 ventanas del backend estén encendidas (gateway en 8080). |
| Gateway: "Port 8080 already in use" | Cierra el programa que usa el puerto 8080 y vuelve a iniciar el gateway. |
| "Tu sesión expiró" | Vuelve a iniciar sesión. |
| Al abrir /admin te devuelve al Inicio | Tu cuenta no es administradora (ingresa con una cuenta ADMIN). |
| Al abrir /admin o /pedidos te manda a Ingresar | No has iniciado sesión. |
