package multiservicioRafael.invenatario.controller;

import java.util.List;
import java.util.Map;
import multiservicioRafael.invenatario.modal.Categoria;
import multiservicioRafael.invenatario.facade.CategoriaFachada;
import multiservicioRafael.invenatario.facade.RolMenuFachada;
import multiservicioRafael.invenatario.facade.AutenticacionFachada;
import multiservicioRafael.invenatario.facade.ServicioFachada;
import multiservicioRafael.invenatario.modal.Marca;
import multiservicioRafael.invenatario.repository.ConfiguracionDao;
import multiservicioRafael.invenatario.repository.Interfaces.ConfiguracionDaoInterface;
import multiservicioRafael.invenatario.repository.UsuarioLogeado;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/configuracion")
public class ControladorConfiguracion {

    private final CategoriaFachada categoriaFachada = new CategoriaFachada();
    private final RolMenuFachada rolMenuFachada = new RolMenuFachada();
    private final AutenticacionFachada autenticacionFachada = new AutenticacionFachada();
    private final ConfiguracionDaoInterface configuracionDao = new ConfiguracionDao();
    private final ServicioFachada servicioFachada = new ServicioFachada();

    @GetMapping("/roles/listar")
    public ResponseEntity<List<Map<String, Object>>> listarRoles() {

        try {
            List<Map<String, Object>> roles = rolMenuFachada.listarRoles();

            if (roles == null || roles.isEmpty()) {
                return ResponseEntity.noContent().build();
            }

            return ResponseEntity.ok(roles);

        } catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();
        }
    }

    @PostMapping("/roles/crear")
    public ResponseEntity<Boolean> crearRol(@RequestBody Map<String, Object> nuevoRol) {
        try {
            boolean guardado = rolMenuFachada.agregarRol(nuevoRol, UsuarioLogeado.getUsuario());

            if (guardado) {
                return ResponseEntity.ok(true);
            } else {
                return ResponseEntity.badRequest().body(false);
            }

        } catch (Exception e) {
            System.out.println("Error en controlador al guardar: " + e.getMessage());

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(false);
        }
    }

    @DeleteMapping("/roles/eliminar/{id}")
    public ResponseEntity<Map<String, Object>> eliminarRol(@PathVariable("id") int idCargo) {
        try {
            Map<String, Object> resultado = rolMenuFachada.eliminarRol(idCargo, UsuarioLogeado.getUsuario());
            boolean ok = Boolean.TRUE.equals(resultado.get("ok"));
            if (ok) {
                return ResponseEntity.ok(resultado);
            }
            String codigo = String.valueOf(resultado.getOrDefault("codigo", "ERROR"));
            if ("NO_ENCONTRADO".equals(codigo)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(resultado);
            }
            if ("ROL_PROTEGIDO".equals(codigo) || "EN_USO".equals(codigo)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(resultado);
            }
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(resultado);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("ok", false, "codigo", "ERROR_INTERNO", "mensaje", "Error interno al eliminar rol."));
        }
    }

    // 1. MÉTODO EXCLUSIVO PARA VALIDAR EN TIEMPO REAL
    @PostMapping("/validar-password-actual")
    public ResponseEntity<Boolean> validarPasswordActual(@RequestBody Map<String, String> datos) {
        try {
            String username = datos.get("username");
            String contrasenaActual = datos.get("contrasenaActual");

            if (username == null || contrasenaActual == null) {
                return ResponseEntity.badRequest().body(false);
            }
            boolean esValida = autenticacionFachada.verificarContrasena(username, contrasenaActual);

            return ResponseEntity.ok(esValida);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(false);
        }
    }

    @PostMapping("/actualizar-password")
    public ResponseEntity<String> actualizarPassword(@RequestBody Map<String, String> datos) {
        try {
            String username = datos.get("username");
            String newPassword = datos.get("newPassword");
            if (username == null || newPassword == null) {
                return ResponseEntity.badRequest().body("DATOS_INCOMPLETOS");
            }
            boolean actualizado = autenticacionFachada.actualizarContrasena(username, newPassword);

            if (actualizado) {
                return ResponseEntity.ok("PASSWORD_ACTUALIZADA");
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("ERROR_AL_ACTUALIZAR");
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("ERROR_INTERNO");
        }
    }

    @GetMapping("/listar-categorias")
    public ResponseEntity<?> obtenerCategorias() {
        try {
            List<Categoria> lista = categoriaFachada.listarCategoria();
            if (lista == null || lista.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NO_CONTENT).body("LISTA_VACIA");
            }
            return ResponseEntity.ok(lista);

        } catch (Exception e) {
            System.out.println("Error en controlador obtenerCategorias: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("ERROR_INTERNO");
        }
    }

    @PutMapping("/categorias/estado")
    public ResponseEntity<String> modificarEstadoCategoria(
            @RequestParam String nombreCategoria,
            @RequestParam String nuevoEstado) {

        try {

            String respuesta = categoriaFachada.modificarEstadoCategoriaSistema(
                            nombreCategoria,
                            nuevoEstado,
                            UsuarioLogeado.getUsuario()
                    );
            System.out.println(respuesta);

            if (respuesta.equals("OK")) {
                return ResponseEntity.ok(respuesta);
            }

            return ResponseEntity.badRequest().body(respuesta);

        } catch (Exception e) {

            System.out.println("Error en controlador al modificar estado: "
                    + e.getMessage());

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("ERROR: " + e.getMessage());
        }
    }

    @PostMapping("/categorias/crear")
    public ResponseEntity<String> crearCategoria(
            @RequestBody Categoria nuevaCategoria) {

        try {

            String respuesta = categoriaFachada.agregarCategoriaSistema(nuevaCategoria, UsuarioLogeado.getUsuario());

            if (respuesta.equals("OK")) {
                return ResponseEntity.ok(respuesta);
            }

            return ResponseEntity.badRequest().body(respuesta);

        } catch (Exception e) {

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("ERROR: " + e.getMessage());
        }
    }

    @GetMapping("/marcas-categorias")
    public ResponseEntity<?> listarMarcasConCategorias() {
        try {
            List<Marca> lista = configuracionDao.listarMarcasConCategorias();
            if (lista == null || lista.isEmpty()) {
                return ResponseEntity.ok(List.of());
            }
            return ResponseEntity.ok(lista);
        } catch (Exception e) {
            System.out.println("Error en controlador listarMarcasConCategorias: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("ERROR_INTERNO");
        }
    }

    @PostMapping("/marcas/crear")
    public ResponseEntity<String> crearMarcaConCategorias(@RequestBody Map<String, Object> datos) {
        try {
            String marcaNombre = (String) datos.get("marcaNombre");
            String marcaEstado = (String) datos.get("marcaEstado");
            List<String> categoriasNombres = (List<String>) datos.get("categoriasNombres");

            if (marcaNombre == null || marcaEstado == null || categoriasNombres == null) {
                return ResponseEntity.badRequest().body("ERROR: Datos incompletos");
            }

            String respuesta = configuracionDao.agregarMarcaConCategorias(
                UsuarioLogeado.getUsuario(), marcaNombre, marcaEstado, categoriasNombres);

            if (respuesta.equals("OK")) {
                return ResponseEntity.ok(respuesta);
            }

            return ResponseEntity.badRequest().body(respuesta);
        } catch (Exception e) {
            System.out.println("Error en controlador al crear marca: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("ERROR: " + e.getMessage());
        }
    }
    @PutMapping("/marcas/editar")
    public ResponseEntity<String> editarMarcaConCategorias(@RequestBody Map<String, Object> datos) {
        try {
            String marcaNombre = (String) datos.get("marcaNombre");
            String marcaEstadoNuevo = (String) datos.get("marcaEstadoNuevo");
            List<String> categoriasNombres = (List<String>) datos.get("categoriasNombres");

            if (marcaNombre == null || marcaEstadoNuevo == null || categoriasNombres == null) {
                return ResponseEntity.badRequest().body("ERROR: Datos incompletos");
            }

            String respuesta = configuracionDao.editarMarcaConCategorias(
                UsuarioLogeado.getUsuario(), marcaNombre, marcaEstadoNuevo, categoriasNombres);

            if (respuesta.equals("OK")) {
                return ResponseEntity.ok(respuesta);
            }

            return ResponseEntity.badRequest().body(respuesta);
        } catch (Exception e) {
            System.out.println("Error en controlador al editar marca: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("ERROR: " + e.getMessage());
        }
    }

    // ─── Servicios con Repuestos ───────────────────────────────────────────────

    @GetMapping("/repuestos")
    public ResponseEntity<?> listarRepuestosDisponibles() {
        try {
            return ResponseEntity.ok(servicioFachada.listarTodosRepuestos());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("ERROR_INTERNO");
        }
    }

    @GetMapping("/servicios")
    public ResponseEntity<?> listarServicios() {
        try {
            return ResponseEntity.ok(servicioFachada.listarServiciosConRepuestos());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("ERROR_INTERNO");
        }
    }

    @PostMapping("/servicios")
    public ResponseEntity<String> crearServicio(@RequestBody Map<String, Object> datos) {
        try {
            String nombre = (String) datos.get("nombre");
            String estado = (String) datos.getOrDefault("estado", "Activo");
            List<Map<String, Object>> repuestos = (List<Map<String, Object>>) datos.getOrDefault("repuestos", List.of());

            if (nombre == null || nombre.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("ERROR: Datos incompletos");
            }

            String respuesta = servicioFachada.crearServicio(
                UsuarioLogeado.getUsuario(), nombre.trim(), estado, repuestos);

            if (respuesta.equals("OK")) return ResponseEntity.ok(respuesta);
            return ResponseEntity.badRequest().body(respuesta);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("ERROR: " + e.getMessage());
        }
    }

    @PutMapping("/servicios")
    public ResponseEntity<String> editarServicio(@RequestBody Map<String, Object> datos) {
        try {
            int idServicio = ((Number) datos.get("id_servicio")).intValue();
            String nombre = (String) datos.get("nombre");
            String estado = (String) datos.getOrDefault("estado", "Activo");
            List<Map<String, Object>> repuestos = (List<Map<String, Object>>) datos.getOrDefault("repuestos", List.of());

            if (nombre == null || nombre.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("ERROR: Datos incompletos");
            }

            String respuesta = servicioFachada.editarServicio(
                UsuarioLogeado.getUsuario(), idServicio, nombre.trim(), estado, repuestos);

            if (respuesta.equals("OK")) return ResponseEntity.ok(respuesta);
            return ResponseEntity.badRequest().body(respuesta);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("ERROR: " + e.getMessage());
        }
    }

}
