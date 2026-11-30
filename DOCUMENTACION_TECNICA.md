# Documentación Técnica - Sistema Multiservicio Rafael 📖

> **Manual Técnico Integral, Catálogo de Endpoints REST API, Especificación de Base de Datos y Guía de Despliegue.**

[![Volver al README](https://img.shields.io/badge/⬅️_Volver-README.md-blue?style=flat-square)](README.md)
[![Ver Arquitectura](https://img.shields.io/badge/🏛️_Ver-Arquitectura-orange?style=flat-square)](ARCHITECTURE.md)

---

## 📋 Tabla de Contenidos

1. [Introducción y Alcance](#1-introducción-y-alcance)
2. [Stack Tecnológico Oficial](#2-stack-tecnológico-oficial)
3. [Estructura del Proyecto Monorepo](#3-estructura-del-proyecto-monorepo)
4. [Esquema de Base de Datos y Funciones PL/pgSQL](#4-esquema-de-base-de-datos-y-funciones-plpgsql)
5. [Catálogo Completo de Endpoints REST API](#5-catálogo-completo-de-endpoints-rest-api)
6. [Módulos Funcionales del Sistema](#6-módulos-funcionales-del-sistema)
7. [Módulo de Seguridad, Auditoría y ThreadLocal](#7-módulo-de-seguridad-auditoría-y-threadlocal)
8. [Servicios de Exportación (PDF y Excel)](#8-servicios-de-exportación-pdf-y-excel)
9. [Integración con APIs Externas (RENIEC / SUNAT / Resend)](#9-integración-con-apis-externas-reniec--sunat--resend)
10. [Frontend Angular: Enrutamiento, Interceptor y Formularios](#10-frontend-angular-enrutamiento-interceptor-y-formularios)
11. [Variables de Entorno y Configuración](#11-variables-de-entorno-y-configuración)
12. [Guía de Despliegue en la Nube](#12-guía-de-despliegue-en-la-nube)
13. [Solución de Problemas Frecuentes (Troubleshooting)](#13-solución-de-problemas-frecuentes-troubleshooting)

---

## 1. Introducción y Alcance

El **Sistema Multiservicio Rafael** es una solución integral diseñada para automatizar todos los procesos de negocio de un taller automotriz y centro de multiservicios. Integra facturación en punto de venta (POS), control de órdenes de trabajo mecánicas por placa vehicular, administración de inventario de repuestos, gestión de compras con proveedores, auditoría de usuarios y analítica en tiempo real.

---

## 2. Stack Tecnológico Oficial

| Capa | Componente | Versión | Propósito Técnico |
| :--- | :--- | :--- | :--- |
| **Backend** | Java JDK | `17 LTS` | Entorno de ejecución de alto rendimiento. |
| **Backend** | Spring Boot | `4.0.6` | Framework RESTful con Spring WebMVC. |
| **Backend** | HikariCP | `5.1.0` | Pool de conexiones JDBC optimizado para PostgreSQL. |
| **Backend** | Apache POI | `5.4.1` | Motor de generación de reportes masivos en Excel (`.xlsx`). |
| **Backend** | OpenPDF | `2.0.3` | Motor de renderizado e impresión de comprobantes en PDF. |
| **Backend** | Resend Java SDK | `3.1.0` | Infraestructura en la nube para correos con códigos OTP. |
| **Database** | PostgreSQL | `15+` | Base de datos relacional alojada en **Supabase**. |
| **Frontend** | Angular | `21.2.16` | Framework SPA cliente con soporte Server-Side Rendering (SSR). |
| **Frontend** | CoreUI Angular | `5.6.24` | Sistema de diseño empresarial responsivo. |
| **Frontend** | Chart.js | `4.5.1` | Motor de gráficos analíticos para dashboards. |
| **Frontend** | SweetAlert2 | `11.26.24` | Sistema moderno de alertas modales interactivas. |
| **DevOps** | Docker | Multi-stage | Empaquetado para despliegue en contenedores en **Render**. |
| **DevOps** | Vercel CLI | Cloud | Alojamiento y CDN del Frontend Angular SSR. |

---

## 3. Estructura del Proyecto Monorepo

```
Proyecto_Sistema_Multiservicio_Rafael/
│
├── backend/
│   ├── src/main/java/multiservicioRafael/invenatario/
│   │   ├── config/
│   │   │   ├── ApiHttpClient.java           # Cliente HTTP reutilizable
│   │   │   ├── ConexionDB.java              # Singleton del Pool HikariCP
│   │   │   ├── CorsConfig.java              # Políticas de acceso cross-origin
│   │   │   ├── EnvLoader.java               # Cargador de variables de entorno
│   │   │   └── UsuarioContextFilter.java    # Filtro contextual de auditoría
│   │   ├── controller/                      # Controladores REST API
│   │   │   ├── ControladorAuditoria.java
│   │   │   ├── ControladorCliente.java
│   │   │   ├── ControladorCompra.java
│   │   │   ├── ControladorDashboard.java
│   │   │   ├── ControladorLogin.java
│   │   │   ├── ControladorMantenimiento.java
│   │   │   ├── ControladorProducto.java
│   │   │   ├── ControladorProveedor.java
│   │   │   ├── ControladorTrabajador.java
│   │   │   └── ControladorVentas.java
│   │   ├── facade/                          # Capa de Fachadas de Negocio
│   │   │   ├── AutenticacionFachada.java
│   │   │   ├── ClienteFachada.java
│   │   │   ├── MantenimientoFachada.java
│   │   │   ├── ProductoFachada.java
│   │   │   └── VentasFachada.java
│   │   ├── modal/                           # Entidades y DTOs de Dominio
│   │   │   ├── Categoria.java, Cliente.java, Marca.java, Producto.java,
│   │   │   └── Servicio.java, Trabajador.java, Usuario.java
│   │   ├── repository/                      # Capa DAO e interfaces
│   │   │   ├── AuditoriaDao.java
│   │   │   ├── ClienteDao.java
│   │   │   ├── MantenimientoDao.java
│   │   │   ├── ProductoDao.java
│   │   │   ├── UsuarioLogeado.java          # ThreadLocal wrapper
│   │   │   └── VentasDao.java
│   │   └── service/
│   │       ├── Patrones/                    # Generador de códigos de verificación
│   │       ├── ServicioExportacion/         # ExportadorService (PDF / Excel)
│   │       └── consultasApi/                # ConsultaDNI, ConsultaRuc, ServicioCorreo
│   ├── Dockerfile                           # Contenedor para despliegue en Render
│   └── pom.xml                              # Dependencias Maven Backend
│
├── frontend/
│   ├── src/app/
│   │   ├── login/                           # Autenticación y recuperación OTP
│   │   ├── sistema/                         # Módulos del Sistema
│   │   │   ├── auditoria/                   # Registro y visualización de logs
│   │   │   ├── cliente/                     # Módulo de clientes y consulta RENIEC/SUNAT
│   │   │   ├── compra/                      # Registro y listado de compras
│   │   │   ├── configuracion/               # Parámetros generales del sistema
│   │   │   ├── dashboard/                   # Métricas y analítica con Chart.js
│   │   │   ├── producto/                    # Catálogo e inventario de repuestos
│   │   │   ├── proveedor/                   # Directorio de proveedores
│   │   │   ├── reabastecimiento/            # Alertas de stock crítico
│   │   │   ├── servicio/                    # Mantenimiento vehicular y ventas POS
│   │   │   └── trabajador/                  # Gestión de personal técnico y usuarios
│   │   ├── app.config.ts                    # Proveedores y módulos de Angular
│   │   ├── app.routes.ts                    # Definición de rutas y Guards
│   │   ├── auth.guard.ts                    # Guard de protección de vistas
│   │   ├── auth.interceptor.ts              # Interceptor HTTP con inyección de cabeceras
│   │   └── config.ts                        # URL base hacia la API REST
│   ├── angular.json
│   └── package.json
│
├── ARCHITECTURE.md                          # Especificación formal de arquitectura
├── DOCUMENTACION_TECNICA.md                 # Este manual técnico oficial
├── README.md                                # Portada del repositorio en GitHub
└── vercel.json                              # Configuración de despliegue en Vercel
```

---

## 4. Esquema de Base de Datos y Funciones PL/pgSQL

La persistencia se ejecuta en **PostgreSQL (Supabase)**. Para garantizar transaccionalidad atómica y máxima velocidad, las operaciones clave se encapsulan en funciones almacenadas PL/pgSQL:

### 🔹 Procedimiento `fn_registrar_venta`
Inserta la cabecera del comprobante, recorre los ítems del carrito (`JSONB`), descuenta automáticamente las existencias en el inventario y escribe el log de auditoría.

```sql
CREATE OR REPLACE FUNCTION public.fn_registrar_venta(
    p_usuario_nombre VARCHAR,
    p_cliente_dni VARCHAR,
    p_tipo_comprobante VARCHAR,
    p_serie VARCHAR,
    p_estado VARCHAR,
    p_metodo_pago VARCHAR,
    p_fecha_emision TIMESTAMP,
    p_descuento_global NUMERIC,
    p_tipo_descuento VARCHAR,
    p_nota TEXT,
    p_detalle JSONB
) RETURNS VARCHAR AS $$
DECLARE
    v_id_venta INT;
BEGIN
    -- 1. Insertar comprobante de venta
    -- 2. Descontar existencias por cada producto en p_detalle
    -- 3. Registrar transacción en la tabla auditoria con p_usuario_nombre
    RETURN 'OK';
END;
$$ LANGUAGE plpgsql;
```

### 🔹 Procedimiento `fn_registrar_orden_mantenimiento`
Crea la orden de trabajo para el taller asociada a una placa vehicular y un mecánico asignado:

```sql
CREATE OR REPLACE FUNCTION public.fn_registrar_orden_mantenimiento(
    p_usuario VARCHAR,
    p_dni_cliente VARCHAR,
    p_placa VARCHAR,
    p_estado VARCHAR,
    p_fecha DATE,
    p_nota TEXT,
    p_precio_mano_obra NUMERIC,
    p_items JSONB
) RETURNS VARCHAR AS $$
BEGIN
    -- Registro atómico de la orden de trabajo, repuestos empleados y auditoría
    RETURN 'OK';
END;
$$ LANGUAGE plpgsql;
```

---

## 5. Catálogo Completo de Endpoints REST API

| Verbo | Ruta del Endpoint | Controlador Java | Descripción y Parámetros |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/login/autenticar` | `ControladorLogin` | Valida credenciales (`usuario`, `password`) y retorna perfil y rol. |
| `POST` | `/api/login/solicitar-codigo` | `ControladorLogin` | Genera y envía por correo un código OTP de 6 dígitos. |
| `POST` | `/api/login/verificar-codigo` | `ControladorLogin` | Valida el código OTP ingresado por el usuario. |
| `POST` | `/api/login/cambiar-password` | `ControladorLogin` | Actualiza la contraseña encriptada tras validar el OTP. |
| `GET` | `/api/ventas/listar` | `ControladorVentas` | Retorna el listado histórico de ventas realizadas. |
| `POST` | `/api/ventas/registrar` | `ControladorVentas` | Procesa y registra una venta POS con su detalle JSON. |
| `GET` | `/api/mantenimiento/listar` | `ControladorMantenimiento` | Retorna las órdenes de mantenimiento del taller. |
| `POST` | `/api/mantenimiento/registrar` | `ControladorMantenimiento` | Registra una orden de servicio vehicular con repuestos y mano de obra. |
| `PUT` | `/api/mantenimiento/actualizar-estado`| `ControladorMantenimiento` | Actualiza el estado (Pendiente, En Proceso, Concluido). |
| `GET` | `/api/productos/listar` | `ControladorProducto` | Retorna el catálogo completo con existencias y precios. |
| `POST` | `/api/productos/guardar` | `ControladorProducto` | Crea o actualiza información de un producto/repuesto. |
| `DELETE`| `/api/productos/eliminar/{id}`| `ControladorProducto` | Desactiva lógicamente un repuesto del inventario. |
| `GET` | `/api/compras/listar` | `ControladorCompra` | Retorna el historial de compras y reabastecimientos. |
| `POST` | `/api/compras/registrar` | `ControladorCompra` | Registra el ingreso de stock procedente de un proveedor. |
| `GET` | `/api/clientes/listar` | `ControladorCliente` | Retorna la lista de clientes registrados. |
| `GET` | `/api/clientes/consulta-dni/{dni}` | `ControladorCliente` | Realiza consulta en tiempo real a la API de RENIEC. |
| `GET` | `/api/clientes/consulta-ruc/{ruc}` | `ControladorCliente` | Realiza consulta en tiempo real a la API de SUNAT. |
| `GET` | `/api/proveedores/listar` | `ControladorProveedor` | Retorna la lista de empresas proveedoras. |
| `GET` | `/api/trabajadores/listar` | `ControladorTrabajador` | Lista de técnicos, mecánicos y administrativos. |
| `GET` | `/api/auditoria/listar` | `ControladorAuditoria` | Retorna el registro de logs, usuario emisor y marcas temporales. |
| `GET` | `/api/dashboard/metricas` | `ControladorDashboard` | KPIs financieros (ventas del mes, órdenes activas, stock bajo). |
| `GET` | `/api/exportar/pdf/venta/{id}` | `ExportadorService` | Genera y descarga el comprobante en PDF (OpenPDF). |
| `GET` | `/api/exportar/excel/ventas` | `ExportadorService` | Genera y descarga el reporte en Excel (Apache POI). |

---

## 6. Módulos Funcionales del Sistema

### 1. Módulo POS (Ventas y Facturación)
* Permite búsqueda de repuestos y servicios en tiempo real.
* Cálculo dinámico de subtotal, IGV (18%), descuentos globales y totales.
* Generación de comprobante en PDF con código QR y desglose detallado.

### 2. Módulo de Mantenimiento Automotriz
* Recepción de vehículo mediante placa de rodaje y kilometraje.
* Asociación de cliente (persona natural o jurídica).
* Agregación de servicios de mano de obra y piezas de recambio del taller.
* Flujo de estados: *Pendiente ➔ En Proceso ➔ Finalizado ➔ Entregado*.

### 3. Módulo de Control de Inventario y Kardex
* Control de stock mínimo para repuestos con alertas visuales.
* Categorización por familias de repuestos y marcas vehiculares.
* Registro de precios de costo y precios sugeridos de venta.

### 4. Módulo de Compras y Reabastecimiento
* Creación de órdenes de compra a proveedores autorizados.
* Incremento automático de stock una vez recepcionada la mercadería.

---

## 7. Módulo de Seguridad, Auditoría y ThreadLocal

Para garantizar la integridad y la no-repudiación de las operaciones en el sistema:

1. **Inyección en Frontend (`auth.interceptor.ts`):** Extrae el usuario activo del `localStorage` y lo incluye en la cabecera HTTP:
   ```typescript
   const authReq = req.clone({
     setHeaders: { 'X-User-Logged': usuarioActivo }
   });
   return next(authReq);
   ```

2. **Captura Contextual en Backend (`UsuarioContextFilter.java`):** Almacena el usuario en `ThreadLocal`:
   ```java
   public class UsuarioLogeado {
       private static final ThreadLocal<String> usuarioThreadLocal = new ThreadLocal<>();
       public static String getUsuario() { return usuarioThreadLocal.get(); }
       public static void setUsuario(String u) { usuarioThreadLocal.set(u); }
       public static void limpiar() { usuarioThreadLocal.remove(); }
   }
   ```
   En el bloque `finally` del filtro se invoca `UsuarioLogeado.limpiar()` para prevenir fugas de memoria en el pool de hilos de Spring Boot.

3. **Escritura en Base de Datos:** Las funciones PL/pgSQL reciben el usuario auditado y lo persisten junto con la fecha y hora de la transacción en la tabla `auditoria`.

---

## 8. Servicios de Exportación (PDF y Excel)

* **OpenPDF (LibrePDF 2.0.3):** Ubicado en `ExportadorService.java`. Crea documentos vectoriales ligeros para boletas y facturas con formateo tabular, logotipo de la empresa y resumen de impuestos.
* **Apache POI (OOXML 5.4.1):** Genera libros de trabajo Excel con estilos personalizados de celda, anchos de columna automáticos y totales acumulados para reportes administrativos mensuales.

---

## 9. Integración con APIs Externas (RENIEC / SUNAT / Resend)

* **Consulta DNI (`ConsultaDNI.java`):** Realiza una petición GET autenticada hacia un proveedor de servicios de consulta de RENIEC para obtener de forma instantánea los nombres y apellidos a partir de un DNI de 8 dígitos.
* **Consulta RUC (`ConsultaRuc.java`):** Valida la clave fiscal de 11 dígitos contra SUNAT retornando la razón social, estado del contribuyente (Habido/Activo) y dirección fiscal registrada.
* **Resend API (`ServicioCorreo.java`):** Conecta vía HTTP con la plataforma **Resend** para la transmisión confiable de correos electrónicos con códigos OTP para restablecimiento de claves.

---

## 10. Frontend Angular: Enrutamiento, Interceptor y Formularios

* **Routing Protegido (`app.routes.ts`):**
  ```typescript
  export const routes: Routes = [
    { path: 'login', component: LoginComponent },
    {
      path: 'sistema',
      component: SistemaComponent,
      canActivate: [AuthGuard],
      children: [
        { path: 'ventas', component: VentasComponent },
        { path: 'mantenimiento', component: MantenimientoComponent },
        { path: 'inventario', component: ProductoComponent }
      ]
    },
    { path: '**', redirectTo: 'login' }
  ];
  ```
* **Formularios Reactivos:** Uso intensivo de `ReactiveFormsModule` (`FormGroup`, `FormControl`, `Validators.required`, `Validators.pattern`) para garantizar consistencia antes de enviar cargas útiles al backend.

---

## 11. Variables de Entorno y Configuración

El archivo `.env` o las variables de entorno de producción deben contener:

```properties
# Base de Datos (Supabase PostgreSQL)
url=jdbc:postgresql://db.xxxx.supabase.co:5432/postgres?sslmode=require
user=postgres.su_usuario
password=su_password_seguro

# Servidor Backend
PORT=8080

# API Externa de Correo OTP
RESEND_API_KEY=re_su_clave_secreta_aqui
```

En el frontend, el archivo `src/app/config.ts` define el endpoint base:
```typescript
export const API_BASE_URL = 'https://su-backend-en-render.onrender.com';
```

---

## 12. Guía de Despliegue en la Nube

### 1. Base de Datos (Supabase)
* Crear instancia PostgreSQL en Supabase.
* Ejecutar scripts DDL de creación de tablas y procedimientos almacenados PL/pgSQL.

### 2. Backend (Render / Docker)
* Crear un nuevo servicio Web Service en Render apuntando a este repositorio GitHub con raíz en `backend/`.
* Seleccionar el entorno Docker (`Dockerfile` multi-stage build).
* Añadir las variables de entorno (`url`, `user`, `password`, `RESEND_API_KEY`, `PORT=8080`).

### 3. Frontend (Vercel)
* Crear nuevo proyecto en Vercel importando el repositorio.
* Seleccionar raíz de proyecto `frontend/`.
* Vercel aplicará la configuración de `vercel.json` compilando el modo Server-Side Rendering (SSR).

---

## 13. Solución de Problemas Frecuentes (Troubleshooting)

| Error Observado | Causa Frecuente | Solución Aplicada |
| :--- | :--- | :--- |
| `PSQLException: Connection refused` | IP bloqueada o SSL no exigido. | Asegurar que la cadena JDBC incluya `?sslmode=require` y revisar credenciales de Supabase. |
| `CORS error: No Access-Control-Allow-Origin` | Dominio no listado en CORS. | Añadir la URL del frontend en `CorsConfig.java`. |
| `NullPointerException en UsuarioLogeado` | Petición externa sin header `X-User-Logged`. | `UsuarioContextFilter` asigna por defecto `'SISTEMA_ANONIMO'` si el header no está presente. |
| `Error 401 en Angular al navegar` | Token o sesión expirada en `localStorage`. | El `AuthGuard` redirige automáticamente a la pantalla de `/login`. |

---
*Manual técnico oficial del Sistema Multiservicio Rafael.*
