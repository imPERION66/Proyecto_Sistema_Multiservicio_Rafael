package multiservicioRafael.invenatario.facade;

import multiservicioRafael.invenatario.modal.Trabajador;
import multiservicioRafael.invenatario.repository.TrabajadorDao;
import multiservicioRafael.invenatario.repository.Interfaces.TrabajadorDaoInterfas;
import multiservicioRafael.invenatario.service.ServicioExportacion.ExportadorService;
import multiservicioRafael.invenatario.service.consultasApi.ServicioCorreo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TrabajadorFachada {

    private final TrabajadorDaoInterfas trabajadorDao;
    private final ExportadorService exportador;

    public TrabajadorFachada() {
        this.trabajadorDao = new TrabajadorDao();
        this.exportador = ExportadorService.getInstancia();
    }
    public String nuevoTrabajador(Map<String, Object> datos, String usuarioLogueado) {
        Trabajador t = new Trabajador();
        t.setNumeroDocumento(obtenerStringSeguro(datos.get("numeroDocumento"), ""));
        t.setNombre(obtenerStringSeguro(datos.get("nombre"), ""));
        t.setApellido_paterno(obtenerStringSeguro(datos.get("apellido_paterno"), ""));
        t.setApellido_materno(obtenerStringSeguro(datos.get("apellido_materno"), ""));
        t.setCelular(obtenerStringSeguro(datos.get("celular"), ""));
        t.setCorreo(obtenerStringSeguro(datos.get("correo"), ""));
        t.setDireccion(obtenerStringSeguro(datos.get("direccion"), ""));
        t.setDocumento(obtenerStringSeguro(datos.get("nombre_documento"), "DNI"));
        t.setCargo(obtenerStringSeguro(datos.get("nombre_cargo"), ""));
        t.setEstado(obtenerStringSeguro(datos.get("estado"), "Activo"));

        String usuarioAcceso = obtenerStringSeguro(datos.get("usuario"), null);
        String contrasena = datos.get("contrasena") != null ? String.valueOf(datos.get("contrasena")) : null;
        if (contrasena != null && contrasena.trim().isEmpty()) {
            contrasena = null;
        }
        String quienRegistra = obtenerStringSeguro(datos.get("usuarioLogueado"), usuarioLogueado);
        if (quienRegistra == null || quienRegistra.isBlank()) {
            return "error_usuario_logueado_no_existe";
        }

        return trabajadorDao.agregarTranbajador(t, usuarioAcceso, contrasena, quienRegistra);
    }
    public String actualizarTrabajador(String dni, Map<String, Object> datosActualizados, String usuarioLogueado) {
        Trabajador t = new Trabajador();
        t.setNumeroDocumento(dni != null ? dni.trim() : "");
        t.setNombre(datosActualizados.get("nombre") != null ? String.valueOf(datosActualizados.get("nombre")).trim() : "");
        t.setApellido_paterno(datosActualizados.get("apellido_paterno") != null ? String.valueOf(datosActualizados.get("apellido_paterno")).trim() : "");
        t.setApellido_materno(datosActualizados.get("apellido_materno") != null ? String.valueOf(datosActualizados.get("apellido_materno")).trim() : "");
        t.setCelular(datosActualizados.get("celular") != null ? String.valueOf(datosActualizados.get("celular")).trim() : "");
        t.setCorreo(datosActualizados.get("correo") != null ? String.valueOf(datosActualizados.get("correo")).trim() : "");
        t.setDireccion(datosActualizados.get("direccion") != null ? String.valueOf(datosActualizados.get("direccion")).trim() : "");
        t.setCargo(datosActualizados.get("cargo") != null ? String.valueOf(datosActualizados.get("cargo")).trim() : "");

        String estadoForm = datosActualizados.get("estado") != null ? String.valueOf(datosActualizados.get("estado")).trim() : "";
        t.setEstado(estadoForm.isEmpty() ? "Activo" : estadoForm);

        String username = datosActualizados.get("usuario") != null ? String.valueOf(datosActualizados.get("usuario")).trim() : null;
        if (username != null && username.isEmpty()) {
            username = null;
        }

        String password = datosActualizados.get("contrasena") != null ? String.valueOf(datosActualizados.get("contrasena")) : null;

        return trabajadorDao.editarTrabajador(t, usuarioLogueado, username, password);
    }
    public boolean existeDniTrabajador(String dni) {
        return trabajadorDao.existeDni(dni);
    }
    public ArrayList<Trabajador> obtenerListaTrabajadores() {
        ArrayList<Trabajador> trabajadores = trabajadorDao.listTrabajador();
        for (Trabajador t : trabajadores) {
            System.out.println(t);
        }
        return trabajadores;
    }
    public List<Map<String, Object>> obtenerListaDocumentos() {
        ArrayList<Map<String, Object>> docs = trabajadorDao.listarDocumentos();
        return docs;
    }
    public List<Map<String, Object>> obtenerListaCargos() {
        ArrayList<Map<String, Object>> cargos = trabajadorDao.listarCargos();
        return cargos;
    }
    public byte[] generarPDFBytes(List<Map<String, Object>> trabajadores) throws Exception {
        String[] headers = {"Documento", "Nombre", "Apellido", "Cargo", "Estado", "Fecha Registro"};
        String[] keys = {"numeroDocumento", "nombre", "apellido_paterno", "cargo", "estado", "fecha_registro"};
        float[] pesos = {3f, 3.5f, 4.5f, 4f, 2.5f, 3.5f};

        return exportador.generarPDF("Reporte de Personal", headers, keys, pesos, trabajadores);
    }
    public byte[] generarExcelBytes(List<Map<String, Object>> trabajadores) throws Exception {
        String[] headers = {"DOCUMENTO", "NOMBRE", "APELLIDO", "CARGO", "ESTADO", "FECHA REGISTRO"};
        String[] keys = {"numeroDocumento", "nombre", "apellido_paterno", "cargo", "estado", "fecha_registro"};

        return exportador.generarExcel("Reporte de Personal", headers, keys, trabajadores);
    }

    public Map<String, Object> obtenerMiPerfil(String usuarioLogueado) {
        if (usuarioLogueado == null || usuarioLogueado.isBlank()) {
            return null;
        }
        return trabajadorDao.obtenerPerfilPorUsuario(usuarioLogueado.trim());
    }

    public Map<String, Object> actualizarMiPerfil(String usuarioLogueado, Map<String, Object> datos) {
        Map<String, Object> error = new java.util.LinkedHashMap<>();
        if (usuarioLogueado == null || usuarioLogueado.isBlank()) {
            error.put("ok", false);
            error.put("codigo", "NO_AUTENTICADO");
            error.put("mensaje", "Sesión no identificada.");
            return error;
        }

        String celular = obtenerStringSeguro(datos != null ? datos.get("celular") : null, "");
        String direccion = obtenerStringSeguro(datos != null ? datos.get("direccion") : null, "");

        if (!celular.matches("^\\d{9}$")) {
            error.put("ok", false);
            error.put("codigo", "CELULAR_INVALIDO");
            error.put("mensaje", "El número de celular debe contener exactamente 9 dígitos numéricos.");
            return error;
        }

        if (direccion.isEmpty() || direccion.length() > 200) {
            error.put("ok", false);
            error.put("codigo", "DIRECCION_INVALIDA");
            error.put("mensaje", "La dirección es obligatoria y no puede superar los 200 caracteres.");
            return error;
        }

        return trabajadorDao.actualizarMiPerfil(usuarioLogueado.trim(), celular, direccion);
    }

    public Map<String, Object> actualizarMiFotoPerfil(String usuarioLogueado, String fotoBase64) {
        Map<String, Object> error = new java.util.LinkedHashMap<>();
        if (usuarioLogueado == null || usuarioLogueado.isBlank()) {
            error.put("ok", false);
            error.put("codigo", "NO_AUTENTICADO");
            error.put("mensaje", "Sesión no identificada.");
            return error;
        }

        if (fotoBase64 != null && !fotoBase64.isBlank()) {
            String trimmed = fotoBase64.trim();
            boolean formatoValido = trimmed.startsWith("data:image/jpeg;base64,")
                    || trimmed.startsWith("data:image/jpg;base64,")
                    || trimmed.startsWith("data:image/png;base64,")
                    || trimmed.startsWith("data:image/webp;base64,");
            if (!formatoValido) {
                error.put("ok", false);
                error.put("codigo", "FORMATO_INVALIDO");
                error.put("mensaje", "Solo se permiten imágenes en formato JPG, PNG o WEBP.");
                return error;
            }
            if (trimmed.length() > 550_000) {
                error.put("ok", false);
                error.put("codigo", "IMAGEN_MUY_GRANDE");
                error.put("mensaje", "La imagen supera el tamaño máximo permitido.");
                return error;
            }
        }

        return trabajadorDao.actualizarFotoPerfil(usuarioLogueado.trim(), fotoBase64);
    }

    public Map<String, Object> enviarCorreoCorporativo(String usuarioLogueado, Map<String, String> datos) {
        Map<String, Object> resp = new java.util.LinkedHashMap<>();
        String correo = datos != null && datos.get("correo") != null ? datos.get("correo").trim() : "";
        String nombreTrabajador = datos != null && datos.get("nombreTrabajador") != null ? datos.get("nombreTrabajador").trim() : "";
        String asunto = datos != null && datos.get("asunto") != null ? datos.get("asunto").trim() : "";
        String mensaje = datos != null && datos.get("mensaje") != null ? datos.get("mensaje").trim() : "";

        if (correo.isEmpty() || !correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            resp.put("ok", false);
            resp.put("mensaje", "El correo del trabajador no es válido.");
            return resp;
        }
        if (asunto.isEmpty() || asunto.length() > 120) {
            resp.put("ok", false);
            resp.put("mensaje", "Ingresa un asunto válido (máximo 120 caracteres).");
            return resp;
        }
        if (mensaje.isEmpty() || mensaje.length() > 2000) {
            resp.put("ok", false);
            resp.put("mensaje", "Ingresa un mensaje válido (máximo 2000 caracteres).");
            return resp;
        }

        String nombreRemitente = "Administración";
        if (usuarioLogueado != null && !usuarioLogueado.isBlank()) {
            Map<String, Object> perfilAdmin = trabajadorDao.obtenerPerfilPorUsuario(usuarioLogueado.trim());
            if (perfilAdmin != null) {
                String nom = obtenerStringSeguro(perfilAdmin.get("nombre"), "");
                String ape = obtenerStringSeguro(perfilAdmin.get("apellido_paterno"), "");
                String rol = obtenerStringSeguro(perfilAdmin.get("rol"), "");
                String completo = (nom + " " + ape).trim();
                if (!completo.isEmpty()) {
                    nombreRemitente = rol.isEmpty() ? completo : completo + " (" + rol + ")";
                }
            }
        }

        boolean enviado = ServicioCorreo.getInstancia().enviarCorreoCorporativoTrabajador(
                correo, nombreTrabajador, asunto, mensaje, nombreRemitente
        );

        if (enviado) {
            resp.put("ok", true);
            resp.put("mensaje", "Correo corporativo enviado correctamente a " + correo);
        } else {
            resp.put("ok", false);
            resp.put("mensaje", "No se pudo enviar el correo en este momento. Intenta nuevamente.");
        }
        return resp;
    }

    private String obtenerStringSeguro(Object valor, String valorDefecto) {
        if (valor == null) {
            return valorDefecto;
        }
        String resultado = String.valueOf(valor).trim();
        return resultado.isEmpty() ? valorDefecto : resultado;
    }
}
