# Arquitectura del Sistema - Multiservicio Rafael 🏛️

> **Documento Oficial de Especificación Arquitectónica, Patrones de Diseño de Software y Flujo de Procesos.**

[![Volver al README](https://img.shields.io/badge/⬅️_Volver-README.md-blue?style=flat-square)](README.md)
[![Ver Documentación Técnica](https://img.shields.io/badge/📖_Ver-Documentación_Técnica-green?style=flat-square)](DOCUMENTACION_TECNICA.md)

---

## 📌 1. Visión General de la Arquitectura

El **Sistema Multiservicio Rafael** está concebido bajo una **Arquitectura en N-Capas (N-Tier Architecture)** distribuida y desacoplada, orientada a servicios RESTful. Esta estructura garantiza alta mantenibilidad, escalabilidad horizontal, seguridad y separación estricta de responsabilidades (**SRP - Single Responsibility Principle**).

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                       CAPA 1: PRESENTACIÓN (FRONTEND)                       │
│  ┌───────────────────────────────────────────────────────────────────────┐  │
│  │  Angular 21 (Standalone Components, Forms Reactivos, Server-Side SSR) │  │
│  │  - Interceptores HTTP (auth.interceptor.ts -> inyección X-User-Logged) │  │
│  │  - Guards de Seguridad (auth.guard.ts -> CanActivate)                 │  │
│  │  - UI Suite: CoreUI Angular 5.6 + Chart.js 4.5                        │  │
│  └───────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
                                      ▲
                                      │ Peticiones HTTPS / Contratos JSON
                                      ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                       CAPA 2: CONTROLADORA (REST API)                       │
│  ┌───────────────────────────────────────────────────────────────────────┐  │
│  │  Spring Boot WebMVC 4.0.6 (@RestController, @CrossOrigin)             │  │
│  │  - Filtro Contextual: UsuarioContextFilter (Aislamiento ThreadLocal)  │  │
│  │  - Controladores: ControladorVentas, ControladorMantenimiento, etc.  │  │
│  └───────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
                                      ▲
                                      │ Invocación de casos de uso
                                      ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                    CAPA 3: NEGOCIO Y ORQUESTACIÓN (FACADE)                  │
│  ┌───────────────────────────────────────────────────────────────────────┐  │
│  │  Patrón Fachada (multiservicioRafael.invenatario.facade.*)            │  │
│  │  - VentasFachada, MantenimientoFachada, ClienteFachada, etc.          │  │
│  │  - Validación de reglas de negocio, stock y composición transaccional │  │
│  └───────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
                                      ▲
                                      │ Abstracción de acceso a datos
                                      ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                   CAPA 4: ACCESO A DATOS (DAO & HIKARICP)                   │
│  ┌───────────────────────────────────────────────────────────────────────┐  │
│  │  Data Access Object (multiservicioRafael.invenatario.repository.*)     │  │
│  │  - Contratos: *DaoInterface -> Implementaciones: *Dao                 │  │
│  │  - Pool de Conexiones JDBC: HikariCP 5.1 (ConexionDB Singleton)      │  │
│  │  - Invocación de Stored Procedures vía CallableStatement              │  │
│  └───────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
                                      ▲
                                      │ Conexión JDBC Pool SSL
                                      ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                    CAPA 5: PERSISTENCIA (DATABASE ENGINE)                   │
│  ┌───────────────────────────────────────────────────────────────────────┐  │
│  │  PostgreSQL 15+ en Supabase Cloud                                      │  │
│  │  - Funciones PL/pgSQL atómicas (fn_registrar_venta, etc.)            │  │
│  │  - Triggers automáticos para auditoría y actualización de existencias │  │
│  └───────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 🧩 2. Estructura Unificada del Código (Monorepo)

A diferencia de versiones preliminares multi-repositorio, la plataforma consolida backend y frontend en un solo proyecto organizado:

```
Proyecto_Sistema_Multiservicio_Rafael/
├── backend/
│   └── src/main/java/multiservicioRafael/invenatario/
│       ├── config/               # Configuración CORS, Pool HikariCP y ContextFilter
│       ├── controller/           # Controladores REST Spring Boot
│       ├── facade/               # Capa de Fachadas (Lógica de Negocio)
│       ├── modal/                # Entidades y DTOs de dominio
│       ├── repository/           # Capa DAO e interfaces de persistencia
│       └── service/              # Servicios de exportación (Excel/PDF) y APIs externas
├── frontend/
│   └── src/app/
│       ├── login/                # Componente de autenticación y reseteo OTP
│       ├── sistema/              # Módulos del ERP (Ventas, Mantenimiento, Inventario...)
│       ├── auth.guard.ts         # Protección de navegación de rutas
│       ├── auth.interceptor.ts   # Inyector HTTP de headers de sesión
│       └── config.ts             # Configuración de URLs de la API REST
```

---

## 🔄 3. Diagramas de Flujo y Secuencia del Sistema

### Diagrama 1: Flujo Global de Petición y Auditoría Contextual

```mermaid
graph TD
    subgraph Cliente [Frontend Angular 21]
        UI[Vista / Componente CoreUI] --> Form[Formularios Reactivos]
        Form --> Interceptor[AuthInterceptor: inyecta X-User-Logged]
    end

    subgraph Backend [Servidor REST Spring Boot 4.0]
        Interceptor -->|HTTP POST JSON| Filter[UsuarioContextFilter: ThreadLocal set]
        Filter --> Controller[Controlador REST]
        Controller --> Facade[Patrón Fachada]
        Facade --> DAO[Patrón DAO]
        DAO --> Pool[HikariCP Connection Pool]
    end

    subgraph BaseDatos [PostgreSQL Supabase]
        Pool -->|CallableStatement| PLSQL[Procedimientos PL/pgSQL]
        PLSQL --> Tables[(Tablas Operativas)]
        PLSQL --> Audit[(Tabla Auditoria)]
    end

    Filter -.->|En bloque finally| Cleanup[UsuarioLogeado.limpiar]
```

---

### Diagrama 2: Secuencia de Registro de Mantenimiento Vehicular

```mermaid
sequenceDiagram
    autonumber
    actor Tecnico as Mecánico / Recepcionista
    participant UI as Angular (crear-mantenimiento.ts)
    participant Interceptor as auth.interceptor.ts
    participant Filter as UsuarioContextFilter
    participant Controller as ControladorMantenimiento
    participant Facade as MantenimientoFachada
    participant DAO as MantenimientoDao
    participant Pool as HikariCP (ConexionDB)
    participant DB as PostgreSQL (Supabase)

    Tecnico->>UI: Ingresa Placa, DNI Cliente, Repuestos y Servicios
    UI->>Interceptor: POST /api/mantenimiento/registrar (JSON)
    Interceptor->>Filter: Envía cabecera 'X-User-Logged: jcruz'
    Filter->>Filter: UsuarioLogeado.setUsuario("jcruz")
    Filter->>Controller: Invoca registrarOrden(dto)
    Controller->>Facade: procesarRegistroOrden(dto, "jcruz")
    Facade->>DAO: guardarOrdenMantenimiento(dto)
    DAO->>Pool: ConexionDB.getInstance().getConnection()
    Pool-->>DAO: Retorna conexión JDBC activa
    DAO->>DB: CallableStatement -> public.fn_registrar_orden_mantenimiento(...)
    DB->>DB: Inserta orden + items detalle + registro auditoría
    DB-->>DAO: Retorna 'OK: Orden #205 Registrada'
    DAO-->>Facade: Retorna estado exitoso
    Facade-->>Controller: DTO de respuesta
    Controller-->>Interceptor: HTTP 200 OK
    Interceptor-->>UI: Deserializa respuesta
    UI-->>Tecnico: Notificación SweetAlert2 de éxito
    Filter->>Filter: UsuarioLogeado.limpiar() (Garantiza liberación de memoria)
```

---

## 🛠️ 4. Patrones de Diseño de Software Implementados

### 1. **Model-View-Controller (MVC)**
* **Model:** Clases POJO y DTOs ubicadas en `multiservicioRafael.invenatario.modal` (`Cliente`, `Producto`, `Trabajador`, `Usuario`, `Servicio`).
* **View:** Componentes Angular Standalone con renderizado híbrido (SSR + Client) en `frontend/src/app/sistema/`.
* **Controller:** Controladores `@RestController` en `multiservicioRafael.invenatario.controller` que exponen los endpoints y gestionan el código de respuesta HTTP.

### 2. **Data Access Object (DAO)**
* Desacoplamiento total entre la lógica de negocio y las consultas SQL mediante interfaces segregadas (`VentasDaoInterface`, `MantenimientoDaoInterface`) y sus implementaciones (`VentasDao`, `MantenimientoDao`).
* Centraliza las llamadas a `PreparedStatement` y `CallableStatement` evitando la dispersión de SQL en el código.

### 3. **Patrón Fachada (Facade)**
* Clases intermedias como `VentasFachada`, `MantenimientoFachada` y `AutenticacionFachada`.
* Simplifican operaciones transaccionales complejas orquestando múltiples DAOs, validando reglas de negocio antes de persistir y blindando el controlador de detalles de implementación.

### 4. **Patrón Singleton**
* Implementado en `ConexionDB.java`:
  ```java
  public class ConexionDB {
      private static ConexionDB instance;
      private HikariDataSource dataSource;
      
      private ConexionDB() { /* inicialización de HikariCP */ }
      
      public static synchronized ConexionDB getInstance() {
          if (instance == null) { instance = new ConexionDB(); }
          return instance;
      }
  }
  ```
* Asegura una única instancia del gestor de conexiones, previniendo fugas de sockets y optimizando el consumo de RAM.

### 5. **Patrón ThreadLocal Context Filter (Auditoría Concurrente)**
* Implementado con `UsuarioContextFilter.java` y `UsuarioLogeado.java`.
* Garantiza la seguridad por hilo (**Thread-Safe**), almacenando el identificador del usuario que realiza la petición sin necesidad de agregarlo manualmente como parámetro en cada método del sistema.

### 6. **Patrón Interceptor & Guard (Frontend)**
* `auth.guard.ts`: Proporciona seguridad declarativa evitando accesos no autorizados a las vistas del ERP.
* `auth.interceptor.ts`: Inyecta uniformemente los encabezados de usuario y maneja errores globales de conexión.

---

## 💎 5. Alineación con Principios SOLID

| Principio | Aplicación Práctica en el Proyecto | Archivos de Evidencia |
| :--- | :--- | :--- |
| **S - Single Responsibility** (Responsabilidad Única) | Cada clase tiene un único propósito delimitado. Los controladores solo reciben peticiones HTTP, las fachadas aplican reglas de negocio y los DAOs únicamente persisten datos. | `ControladorVentas.java`<br>`VentasFachada.java`<br>`VentasDao.java` |
| **O - Open/Closed** (Abierto / Cerrado) | El sistema está abierto a la extensión mediante interfaces DAO y cerrado a la modificación de las llamadas de los controladores. | `*DaoInterface.java`<br>`*Dao.java` |
| **L - Liskov Substitution** (Sustitución de Liskov) | Las implementaciones concretas de DAO pueden sustituir a sus respectivas interfaces en los servicios y fachadas sin alterar el comportamiento del sistema. | Inyección de interfaces DAO en Fachadas |
| **I - Interface Segregation** (Segregación de Interfaces) | No existe una interfaz monolítica de base de datos. Se definen contratos específicos y concisos por entidad (`VentasDaoInterface`, `ClienteDaoInterface`). | Paquete `repository` |
| **D - Dependency Inversion** (Inversión de Dependencias) | La capa de fachada depende de abstracciones (interfaces DAO) y no directamente de implementaciones acopladas al motor SQL. | `multiservicioRafael.invenatario.facade` |

---

## 🔒 6. Seguridad y Concurrencia

1. **Prevención de Inyección SQL:** Todas las operaciones de base de datos se ejecutan mediante parámetros de entrada tipados en `CallableStatement` y `PreparedStatement`.
2. **CORS Restrictivo:** `CorsConfig.java` restringe el acceso al Backend limitándolo a los dominios de producción en Vercel y localhost durante el desarrollo.
3. **Auditoría Transaccional:** Cada registro y actualización vincula automáticamente el usuario emisor a nivel de base de datos mediante triggers y funciones PL/pgSQL.
4. **Pool Concurrente:** HikariCP administra un pool dinámico con liberación inmediata de conexiones una vez concluida la transacción.

---
*Documento de Arquitectura oficial del Sistema Multiservicio Rafael.*
