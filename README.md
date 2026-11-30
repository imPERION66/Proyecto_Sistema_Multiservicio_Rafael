# Sistema Multiservicio Rafael 🚗🛠️

> **Plataforma Integral de Gestión Empresarial para Taller Automotriz, Punto de Venta (POS), Control de Inventario, Órdenes de Mantenimiento y Auditoría de Operaciones.**

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.6-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Java 17](https://img.shields.io/badge/Java-17%20LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Angular](https://img.shields.io/badge/Angular-21.2-DD0031?style=for-the-badge&logo=angular&logoColor=white)](https://angular.dev/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Supabase-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)](https://supabase.com/)
[![Vercel](https://img.shields.io/badge/Frontend-Vercel%20SSR-000000?style=for-the-badge&logo=vercel&logoColor=white)](https://sistema-multiservicios-rafael.vercel.app)
[![Docker](https://img.shields.io/badge/Backend-Docker%20%2F%20Render-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://render.com)

---

## 🌐 Enlaces del Proyecto en Producción

* 🚀 **Aplicación Web en Vivo (Frontend Vercel):** [sistema-multiservicios-rafael.vercel.app](https://sistema-multiservicios-rafael.vercel.app)
* 📦 **Repositorio Oficial Monorepo:** [github.com/imPERION66/Proyecto_Sistema_Multiservicio_Rafael](https://github.com/imPERION66/Proyecto_Sistema_Multiservicio_Rafael.git)
* 🏛️ **Documento de Arquitectura de Software:** [Ver ARCHITECTURE.md](ARCHITECTURE.md)
* 📖 **Manual Técnico y Catálogo de APIs:** [Ver DOCUMENTACION_TECNICA.md](DOCUMENTACION_TECNICA.md)

---

## 📌 Descripción General

El **Sistema Multiservicio Rafael** es una solución informática de grado empresarial desarrollada para automatizar, controlar y optimizar los flujos operativos y comerciales de un taller automotriz y centro de multiservicios. 

El sistema centraliza en un único entorno:
1. **Punto de Venta (POS)** con emisión de Boletas y Facturas en PDF.
2. **Recepción y Fichas de Mantenimiento Vehicular** con seguimiento por placa de rodaje, repuestos utilizados y asignación de mano de obra técnica.
3. **Control de Inventario y Kardex** con alertas preventivas de stock mínimo.
4. **Módulo de Compras y Reabastecimiento** a proveedores.
5. **Validación de Identidad en Tiempo Real** mediante consumo de APIs oficiales (DNI vía RENIEC / RUC vía SUNAT).
6. **Trazabilidad y Auditoría Estricta** mediante aislamiento de contexto con `ThreadLocal`.
7. **Dashboard Analítico Financiero** con métricas clave de rendimiento en tiempo real.

---

## 🏛️ Arquitectura del Sistema (Monorepo)

El proyecto está organizado bajo una estructura de **repositorio unificado (Monorepo)**, desacoplando limpiamente la capa cliente de la capa servidora:

```
Proyecto_Sistema_Multiservicio_Rafael/
├── 📁 backend/                # API RESTful en Java 17 / Spring Boot 4.0.6
│   ├── src/main/java/         # Código fuente (Controladores, Fachadas, DAOs, Modelos)
│   ├── Dockerfile             # Configuración de contenedor para despliegue en Render
│   └── pom.xml                # Gestión de dependencias Maven
├── 📁 frontend/               # SPA / SSR en Angular 21 y CoreUI Suite
│   ├── src/app/               # Componentes Standalone, Guards, Interceptors, Vistas
│   ├── angular.json           # Configuración del workspace Angular
│   └── package.json           # Dependencias Node.js y scripts de ejecución
├── 📄 .gitignore              # Reglas de exclusión Git globales
├── 📄 vercel.json             # Enrutamiento y configuración de despliegue en Vercel
├── 📄 ARCHITECTURE.md         # Especificación formal de arquitectura y patrones
├── 📄 DOCUMENTACION_TECNICA.md# Manual técnico, contratos REST y base de datos
└── 📄 README.md               # Portada oficial de documentación
```

---

## 📋 Matriz de Cumplimiento Académico (Curso de Análisis y Diseño de Sistemas)

| Criterio / Requisito | Implementación en este Proyecto | Archivo / Evidencia |
| :--- | :--- | :--- |
| **Arquitectura de Software** | Arquitectura en N-Capas: Presentación (Angular SSR), Controladores REST (Spring Boot), Negocio (Patrón Fachada), Acceso a Datos (Patrón DAO con HikariCP JDBC) y Persistencia (PostgreSQL PL/pgSQL). | 📂 [ARCHITECTURE.md](ARCHITECTURE.md) |
| **Patrones de Diseño Formales** | • **MVC**: Separación de vistas Angular, controladores REST y modelos Java.<br>• **DAO**: Interfaces segregadas (`*DaoInterface`) e implementaciones (`*Dao`).<br>• **Facade**: Clases `*Fachada` para orquestar reglas de negocio complejas.<br>• **Singleton**: Pool `ConexionDB.java`.<br>• **ThreadLocal Filter**: Auditoría en hilo seguro `UsuarioContextFilter.java`. | 📂 `backend/src/.../facade/`<br>📂 `backend/src/.../repository/`<br>📂 `backend/src/.../config/` |
| **Principios SOLID** | Responsabilidad Única (SRP), Abierto/Cerrado (OCP), Sustitución de Liskov (LSP), Segregación de Interfaces (ISP) e Inversión de Dependencias (DIP) aplicados transversalmente. | 📂 [ARCHITECTURE.md](ARCHITECTURE.md#5-alineación-con-principios-solid) |
| **Librerías Empresariales** | • **Apache POI (`5.4.1`)**: Generación dinámica de reportes en Excel (`.xlsx`).<br>• **OpenPDF (`2.0.3`)**: Emisión de boletas y facturas en formato PDF imprimible.<br>• **HikariCP (`5.1.0`)**: Pool de conexiones JDBC ultra-rápido y tolerante a fallos.<br>• **Resend Java (`3.1.0`)**: Notificaciones OTP de seguridad vía correo.<br>• **Chart.js (`4.5.1`) + CoreUI**: Visualización analítica del negocio. | 📂 `backend/pom.xml`<br>📂 `frontend/package.json` |
| **Seguridad y Control de Acceso** | Guards de enrutamiento Angular (`auth.guard.ts`), Interceptor HTTP (`auth.interceptor.ts`), Filtro de contexto `UsuarioContextFilter` e inyección segura con `PreparedStatement` / `CallableStatement`. | 📂 `frontend/src/app/auth.*`<br>📂 `backend/src/.../UsuarioContextFilter.java` |
| **Integraciones Externas** | Consumo REST de servicios de validación de identidad para DNI (RENIEC) y RUC (SUNAT). | 📂 `backend/src/.../service/consultasApi/` |
| **Despliegue Multi-Cloud** | Despliegue productivo y continuo: Frontend en **Vercel**, Backend en **Render (Docker)** y Base de Datos en **Supabase (PostgreSQL)**. | 🌐 [Vercel App](https://sistema-multiservicios-rafael.vercel.app)<br>📂 `Dockerfile`<br>📂 `vercel.json` |

---

## 🛠️ Stack Tecnológico Detallado

### Capa Backend
* **Lenguaje:** Java 17 LTS (OpenJDK)
* **Framework:** Spring Boot 4.0.6 (Spring WebMVC)
* **Persistencia:** JDBC Nativo de alta eficiencia + HikariCP 5.1.0
* **Base de Datos:** PostgreSQL 15+ alojado en Supabase con funciones PL/pgSQL
* **Generación de Reportes:** Apache POI 5.4.1 (Excel) y OpenPDF 2.0.3 (PDF)
* **Manejo de Notificaciones:** Resend API / JavaMail para códigos OTP
* **Contenedor:** Docker Multi-stage Build

### Capa Frontend
* **Framework:** Angular 21.2.16 (Standalone Components + SSR)
* **Diseño y Componentes:** CoreUI Angular 5.6.24 + CoreUI Icons
* **Gráficos Analíticos:** Chart.js 4.5.1
* **Notificaciones UX:** SweetAlert2 11.26.24
* **Entorno de Ejecución:** Node.js `>= 20.19.0` con Express SSR

---

## 🚀 Guía de Instalación y Ejecución Local

### 1. Prerrequisitos
* **Java Development Kit (JDK):** Versión 17 o superior instalada.
* **Node.js:** Versión 20.19.0 o superior (con `npm` 11+).
* **Git:** Para control de versiones.

---

### 2. Clonación del Repositorio
Clonar el proyecto unificado en una sola instrucción:
```bash
git clone https://github.com/imPERION66/Proyecto_Sistema_Multiservicio_Rafael.git
cd Proyecto_Sistema_Multiservicio_Rafael
```

---

### 3. Configuración y Ejecución del Backend (Spring Boot)
1. Abrir una terminal en el directorio del backend:
   ```bash
   cd backend
   ```
2. Configurar el archivo `.env` o las variables de entorno en `src/main/resources/application.properties`:
   ```properties
   url=jdbc:postgresql://db.supabase.co:5432/postgres?sslmode=require
   user=postgres.su_usuario
   password=su_contraseña_segura
   PORT=8080
   RESEND_API_KEY=re_su_api_key_aqui
   ```
3. Compilar y levantar la API REST:
   * En Windows (PowerShell / CMD):
     ```bash
     .\mvnw.cmd clean spring-boot:run
     ```
   * En Linux / macOS:
     ```bash
     ./mvnw clean spring-boot:run
     ```
   *La API estará disponible en:* `http://localhost:8080`

---

### 4. Configuración y Ejecución del Frontend (Angular)
1. Abrir una segunda terminal en el directorio del frontend:
   ```bash
   cd frontend
   ```
2. Instalar las dependencias de Node.js:
   ```bash
   npm install
   ```
3. Verificar la URL de conexión en `src/app/config.ts`:
   ```typescript
   export const API_BASE_URL = 'http://localhost:8080';
   ```
4. Iniciar el servidor local de desarrollo:
   ```bash
   npm run dev
   ```
   *La aplicación web estará disponible en:* `http://localhost:4200`

---

## 👥 Equipo de Desarrollo y Créditos

* **Yhomar Cruz** - *Fullstack Developer & System Architecture* - [imPERION66](https://github.com/imPERION66)
* **José Rodríguez** - *Fullstack Developer* - [jose-rodriguez-p](https://github.com/jose-rodriguez-p)
* **Robert Zegarra** - *Backend & Database Developer* - [ZegarraRobert](https://github.com/ZegarraRobert)

---
*Proyecto adaptado y presentado para el curso de **Análisis y Diseño de Sistemas**.*
