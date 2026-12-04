# 🎩 AppNuevaPanchoVilla — Gestión Integral de Taller Artesanal

Aplicación móvil Android desarrollada en **Kotlin** con **Jetpack Compose**, **Room**, **Retrofit**, **Cámara** y **Sensor físico**, diseñada para administrar la operación diaria de un taller de sombreros artesanales (producción, asistencia, nómina, finanzas y pedidos remotos).

---

## 📱 Funcionalidades principales

- **Pedidos remotos (CRUD completo):** Creación, consulta, edición, eliminación y cambio de estado (`PENDIENTE` → `ENVIADO`) sincronizados con una API REST propia mediante Retrofit.
- **Consulta de clima externa:** Integración independiente con API externa de meteorología para apoyar la logística de despacho y secado de materiales.
- **Control de asistencia y nómina (Room):** Registro de jornadas (turno base de **7:30 a. m. a 3:30 p. m.** con **30 minutos de descanso** = **7.5 horas netas / 450 min**), marcaciones diarias, permisos, horas extra, liquidación por días completos + tarifa por hora suelta y firma digital en pantalla.
- **Gestión financiera y préstamos:** Control de ingresos por pedidos enviados, registro de gastos con foto de recibo y administración de préstamos o deudas con los trabajadores.
- **Multiusuario por roles:** Separación de vistas y permisos entre **Jefe** (administración total) y **Trabajador** (marcación de asistencia, permisos y consulta de su propio historial).
- **Privacidad con sensor físico:** Uso del **sensor de proximidad** en la pantalla de Finanzas para ocultar automáticamente los montos monetarios al acercar la mano o el teléfono y mostrarlos al alejarse.
- **Evidencia fotográfica persistente:** Captura de fotografías reales asociadas a pedidos enviados, recibos de gastos y perfiles de trabajadores mediante `FileProvider`.

---

## 🌐 APIs utilizadas

1. **API propia de Pedidos (MockAPI + Retrofit):**
   - `GET /pedidos` — Lista todos los pedidos registrados en el servidor.
   - `POST /pedidos` — Registra un nuevo pedido con los datos del cliente y productos seleccionados.
   - `PUT /pedidos/{id}` — Actualiza los datos o el estado del pedido a `ENVIADO` junto con la evidencia.
   - `DELETE /pedidos/{id}` — Elimina un pedido del servidor.
2. **API externa de Clima (consulta GET independiente):**
   - Consulta condiciones meteorológicas en tiempo real para apoyar la planeación de entregas y tiempos de producción en el taller, manejando estados de carga, ausencia de datos y errores de red.

---

## 👥 Usuarios de prueba

Para probar la separación de roles y datos en la aplicación:

| Rol | Credencial de acceso | Funcionalidades disponibles |
| :--- | :--- | :--- |
| **Jefe / Administrador** | Clave: **`1234`** | Gestión de trabajadores, turnos, finanzas, nómina con firma, préstamos, gastos y pedidos. |
| **Trabajador 1** | Cédula registrada en la app (ej. **`1088001122`**) | Marcación de llegada, desayuno, salida final, horas extra, permisos y consulta exclusiva de su propio historial. |
| **Trabajador 2** | Segunda cédula registrada por el Jefe (ej. **`1088334455`**) | Sesión independiente sin acceso a los datos personales ni tiempos de otros trabajadores. |

*(Nota: Al iniciar por primera vez, entra como **Jefe** con la clave `1234` y crea dos trabajadores con sus respectivas cédulas en la pestaña **Trabajo** para probar el inicio de sesión multiusuario).*

---

## 🧭 Uso del sensor físico y la cámara

- **Sensor de proximidad (`Sensor.TYPE_PROXIMITY`):** En la pestaña **Finanzas**, acerca la mano o tapa la parte superior de la pantalla del teléfono para ocultar automáticamente los saldos y montos (`$ •••••`); al retirar la mano, los valores vuelven a mostrarse.
- **Cámara (`ActivityResultContracts.TakePicture` + `FileProvider`):**
  - En **Pedidos**, al tocar **Marcar ENVIADO**, se abre la cámara para fotografiar la guía o paquete despachado. La foto queda guardada localmente y sigue visible al cerrar y reabrir la aplicación.
  - También disponible para adjuntar fotos de recibos en **Gastos** y foto de perfil al crear un **Trabajador**.

---

## ⚙️ Instrucciones para compilar y ejecutar

1. Clona este repositorio:
   ```bash
   git clone [https://github.com/TU-USUARIO/AppNuevaPanchoVilla.git](https://github.com/TU-USUARIO/AppNuevaPanchoVilla.git)
