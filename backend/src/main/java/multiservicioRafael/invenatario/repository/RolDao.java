package multiservicioRafael.invenatario.repository;

import multiservicioRafael.invenatario.config.ConexionDB;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import multiservicioRafael.invenatario.repository.Interfaces.RolDaoInterface;

public class RolDao implements RolDaoInterface {

    private static final Set<String> ROLES_PRINCIPALES = Set.of("administrador", "vendedor");

    private boolean esRolPrincipal(String nombre) {
        return nombre != null && ROLES_PRINCIPALES.contains(nombre.trim().toLowerCase());
    }

    @Override
    public ArrayList<Map<String, Object>> listarRolesComoArreglos() {
        ArrayList<Map<String, Object>> listaRoles = new ArrayList<>();
        String sql = "SELECT * FROM public.fn_listar_rol()";
        String sqlAsociados = """
                SELECT c.id_cargo,
                       (SELECT COUNT(*) FROM public.trabajador t WHERE t.id_cargo = c.id_cargo) AS cant_trab,
                       COALESCE((
                           SELECT COUNT(*)
                           FROM public.usuario u
                           JOIN public.rol r ON r.id_rol = u.id_rol
                           WHERE LOWER(TRIM(r.nombre)) = LOWER(TRIM(c.nombre))
                       ), 0) AS cant_usr
                FROM public.cargo c
                """;
        try (Connection con = ConexionDB.getInstance().getConnection()) {
            Map<Integer, Integer> asociadosPorCargo = new HashMap<>();
            try (PreparedStatement psAsoc = con.prepareStatement(sqlAsociados);
                 ResultSet rsAsoc = psAsoc.executeQuery()) {
                while (rsAsoc.next()) {
                    int idCargo = rsAsoc.getInt("id_cargo");
                    int cant = Math.max(rsAsoc.getInt("cant_trab"), rsAsoc.getInt("cant_usr"));
                    asociadosPorCargo.put(idCargo, cant);
                }
            }

            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> rolMap = new LinkedHashMap<>();
                    int idCargo = rs.getInt("id_cargo_ref");
                    String nombreCargo = rs.getString("nombre_cargo");
                    int asociados = asociadosPorCargo.getOrDefault(idCargo, 0);

                    rolMap.put("id", idCargo);
                    rolMap.put("nombre", nombreCargo);
                    rolMap.put("estado", rs.getString("estado_cargo"));
                    rolMap.put("tieneSistema", rs.getBoolean("tiene_sistema"));
                    rolMap.put("asociados", asociados);
                    rolMap.put("esPrincipal", esRolPrincipal(nombreCargo));
                    ArrayList<String> menus = new ArrayList<>();
                    java.sql.Array pgArray = rs.getArray("menus");
                    if (pgArray != null) {
                        String[] arregloMenus = (String[]) pgArray.getArray();
                        if (arregloMenus != null) {
                            menus.addAll(Arrays.asList(arregloMenus));
                        }
                    }
                    rolMap.put("menus", menus);

                    listaRoles.add(rolMap);
                }
            }
        } catch (Exception e) {
            System.err.println("Error al listar roles: " + e.getMessage());
            e.printStackTrace();
        }
        return listaRoles;
    }

    @Override
    public boolean actualizarRolCompleto(String nombreRol, String estado, String usuarioOperador, ArrayList<String> menus) {
        String sql = "{ ? = call public.fn_actualizar_rol_completo(?, ?, ?, ?) }";

        try (Connection con = ConexionDB.getInstance().getConnection(); CallableStatement cs = con.prepareCall(sql)) {

            cs.registerOutParameter(1, Types.VARCHAR);

            System.out.println("DEBUG - ROL: " + nombreRol);
            cs.setString(2, nombreRol);

            System.out.println("DEBUG - ESTADO: " + estado);
            cs.setString(3, estado);

            System.out.println("DEBUG - USUARIO: " + usuarioOperador);
            cs.setString(4, usuarioOperador);

            if (menus == null) {
                menus = new ArrayList<>();
            }
            System.out.println("DEBUG - MENUS: " + menus);

            java.sql.Array pgArray = con.createArrayOf("VARCHAR", menus.toArray(new String[0]));
            cs.setArray(5, pgArray);

            cs.execute();

            String resultado = cs.getString(1);
            System.out.println("DEBUG - RESULTADO FUNCION: " + resultado);

            return "actualizado".equalsIgnoreCase(resultado);

        } catch (Exception e) {
            System.err.println("ERROR CRÍTICO EN ACTUALIZAR ROL:");
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean agregarRol(String usuario, Map<String, Object> nuevoRol) {
        String sql = "{? = call public.fn_insertar_rol_completo(?, ?, ?, ?)}";
        try (Connection con = ConexionDB.getInstance().getConnection(); CallableStatement cs = con.prepareCall(sql)) {
            cs.registerOutParameter(1, java.sql.Types.VARCHAR);
            cs.setString(2, (String) nuevoRol.get("nombre"));
            cs.setString(3, (boolean) nuevoRol.get("activo") ? "Activo" : "Inactivo");
            cs.setString(4, usuario);
            ArrayList<String> menus = (ArrayList<String>) nuevoRol.get("menus");
            java.sql.Array pgArray = con.createArrayOf("VARCHAR", menus.toArray(new String[0]));
            cs.setArray(5, pgArray);
            cs.execute();
            String resultado = cs.getString(1);
            return "insertado".equals(resultado);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Map<String, Object> eliminarRol(int idCargo, String usuarioOperador) {
        Map<String, Object> resp = new LinkedHashMap<>();

        try (Connection con = ConexionDB.getInstance().getConnection()) {
            // 1. Verificar existencia del cargo
            String nombreCargo = null;
            String estadoCargo = null;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT nombre, estado FROM public.cargo WHERE id_cargo = ?")) {
                ps.setInt(1, idCargo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        nombreCargo = rs.getString("nombre");
                        estadoCargo = rs.getString("estado");
                    }
                }
            }

            if (nombreCargo == null) {
                resp.put("ok", false);
                resp.put("codigo", "NO_ENCONTRADO");
                resp.put("mensaje", "El rol seleccionado no existe o ya fue eliminado.");
                return resp;
            }

            // 2. Proteger roles principales del sistema
            if (esRolPrincipal(nombreCargo)) {
                resp.put("ok", false);
                resp.put("codigo", "ROL_PROTEGIDO");
                resp.put("mensaje", "El rol '" + nombreCargo + "' es un rol principal del sistema y no puede eliminarse.");
                return resp;
            }

            // 3. Verificar si tiene trabajadores asociados
            int cantTrabajadores = 0;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT COUNT(*) FROM public.trabajador WHERE id_cargo = ?")) {
                ps.setInt(1, idCargo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        cantTrabajadores = rs.getInt(1);
                    }
                }
            }

            // 4. Buscar fila espejo en tabla rol y verificar usuarios asociados
            Integer idRol = null;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT id_rol FROM public.rol WHERE LOWER(TRIM(nombre)) = LOWER(TRIM(?)) LIMIT 1")) {
                ps.setString(1, nombreCargo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        idRol = rs.getInt("id_rol");
                    }
                }
            }

            int cantUsuarios = 0;
            if (idRol != null) {
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT COUNT(*) FROM public.usuario WHERE id_rol = ?")) {
                    ps.setInt(1, idRol);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            cantUsuarios = rs.getInt(1);
                        }
                    }
                }
            }

            int totalAsociados = Math.max(cantTrabajadores, cantUsuarios);
            if (totalAsociados > 0) {
                resp.put("ok", false);
                resp.put("codigo", "EN_USO");
                resp.put("mensaje", "No se puede eliminar el rol '" + nombreCargo + "' porque tiene "
                        + totalAsociados + " trabajador(es) o usuario(s) asociado(s). Desactívelo desde Editar.");
                return resp;
            }

            // 5. Eliminación atómica en transacción
            boolean prevAutoCommit = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                if (idRol != null) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "DELETE FROM public.acceso_menu WHERE id_rol = ?")) {
                        ps.setInt(1, idRol);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = con.prepareStatement(
                            "DELETE FROM public.rol WHERE id_rol = ?")) {
                        ps.setInt(1, idRol);
                        ps.executeUpdate();
                    }
                }

                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM public.cargo WHERE id_cargo = ?")) {
                    ps.setInt(1, idCargo);
                    ps.executeUpdate();
                }

                // 6. Registrar auditoría si el operador existe en tabla usuario
                if (usuarioOperador != null && !usuarioOperador.isBlank()) {
                    Integer idUsuarioOperador = null;
                    try (PreparedStatement ps = con.prepareStatement(
                            "SELECT id_usuario FROM public.usuario WHERE usuario = ? LIMIT 1")) {
                        ps.setString(1, usuarioOperador);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                idUsuarioOperador = rs.getInt("id_usuario");
                            }
                        }
                    }

                    if (idUsuarioOperador != null) {
                        int idAuditoria = 0;
                        try (PreparedStatement ps = con.prepareStatement(
                                "INSERT INTO public.auditoria DEFAULT VALUES RETURNING id_auditoria");
                             ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                idAuditoria = rs.getInt(1);
                            }
                        }

                        if (idAuditoria > 0) {
                            String datosAnteriores = String.format(
                                    "{\"id_cargo\":%d,\"nombre\":\"%s\",\"estado\":\"%s\"}",
                                    idCargo,
                                    nombreCargo.replace("\"", "\\\""),
                                    estadoCargo != null ? estadoCargo.replace("\"", "\\\"") : "");
                            try (PreparedStatement ps = con.prepareStatement(
                                    "INSERT INTO public.detalle_auditoria " +
                                    "(id_auditoria, id_usuario, tabla_afectada, id_registro, tipo_accion, descripcion, datos_anteriores) " +
                                    "VALUES (?, ?, 'cargo_rol', ?, 'DELETE', ?, ?)")) {
                                ps.setInt(1, idAuditoria);
                                ps.setInt(2, idUsuarioOperador);
                                ps.setInt(3, idCargo);
                                ps.setString(4, "Eliminación de rol sin asociados: " + nombreCargo);
                                ps.setString(5, datosAnteriores);
                                ps.executeUpdate();
                            }
                        }
                    }
                }

                con.commit();
                resp.put("ok", true);
                resp.put("codigo", "ELIMINADO");
                resp.put("mensaje", "El rol '" + nombreCargo + "' fue eliminado correctamente.");
                return resp;

            } catch (Exception txEx) {
                con.rollback();
                throw txEx;
            } finally {
                con.setAutoCommit(prevAutoCommit);
            }

        } catch (Exception e) {
            System.err.println("ERROR CRÍTICO EN ELIMINAR ROL: " + e.getMessage());
            e.printStackTrace();
            resp.put("ok", false);
            resp.put("codigo", "ERROR_INTERNO");
            resp.put("mensaje", "No se pudo eliminar el rol: " + e.getMessage());
            return resp;
        }
    }
}
