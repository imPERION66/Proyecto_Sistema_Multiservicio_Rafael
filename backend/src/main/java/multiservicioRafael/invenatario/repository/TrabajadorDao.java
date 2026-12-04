package multiservicioRafael.invenatario.repository;
import multiservicioRafael.invenatario.config.ConexionDB;
import multiservicioRafael.invenatario.repository.Interfaces.TrabajadorDaoInterfas;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import multiservicioRafael.invenatario.modal.Trabajador;

public class TrabajadorDao implements TrabajadorDaoInterfas {

    private static volatile boolean columnaFotoVerificada = false;

    public static void asegurarColumnaFotoPerfil(Connection conexion) {
        if (columnaFotoVerificada || conexion == null) {
            return;
        }
        synchronized (TrabajadorDao.class) {
            if (columnaFotoVerificada) {
                return;
            }
            try (Statement st = conexion.createStatement()) {
                st.execute("ALTER TABLE public.trabajador ADD COLUMN IF NOT EXISTS foto_perfil TEXT");
                columnaFotoVerificada = true;
            } catch (Exception e) {
                System.err.println("Aviso verificando columna foto_perfil: " + e.getMessage());
            }
        }
    }
    @Override
    public ArrayList<Trabajador> listTrabajador() {
        ArrayList<Trabajador> trabajadores = new ArrayList<>();
        String sql = "SELECT * FROM public.fn_listar_trabajadores_completo()";

        try (Connection conexion = ConexionDB.getInstance().getConnection(); PreparedStatement sc = conexion.prepareStatement(sql); ResultSet resultado = sc.executeQuery()) {

            while (resultado.next()) {
                String nroDoc = resultado.getString("nro_documento");
                String nom = resultado.getString("nombre");
                String apePat = resultado.getString("apellido_paterno");
                String apeMat = resultado.getString("apellido_materno");
                String cel = resultado.getString("celular");
                String correo = resultado.getString("correo");
                String direccion = resultado.getString("direccion");
                if (direccion == null) {
                    direccion = "";
                }
                String cargo = resultado.getString("cargo");
                String estado = resultado.getString("estado");
                String fechacompleta = resultado.getString("fecha_registro");
                String soloFecha = "";
                String soloHora = "";

                if (fechacompleta != null && fechacompleta.length() >= 19) {
                    soloFecha = fechacompleta.substring(0, 10); 
                    soloHora = fechacompleta.substring(11, 19);  
                }
                Trabajador t = new Trabajador(
                        nroDoc, 
                        nroDoc, 
                        nom, 
                        apeMat, 
                        apePat,
                        cel, 
                        correo, 
                        direccion, 
                        cargo, 
                        estado, 
                        soloFecha, 
                        soloHora 
                );

                trabajadores.add(t);
            }
        } catch (Exception e) {
            System.err.println("Error en listTrabajador: " + e.getMessage());
            e.printStackTrace();
        }
        return trabajadores;
    }

    @Override
    public boolean existeDni(String dni) {
        String sql = "SELECT 1 FROM trabajador WHERE nro_documento = ? LIMIT 1";
        try (Connection conexion = ConexionDB.getInstance().getConnection(); PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, dni);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            System.err.println("Error validando DNI: " + e.getMessage());
        }
        return false;
    }

    @Override
    public ArrayList<Map<String, Object>> listarCargos() {
        ArrayList<Map<String, Object>> lista = new ArrayList<>();
        String sql = "SELECT id_cargo, nombre FROM cargo WHERE estado = 'Activo' ORDER BY nombre";
        try (Connection conexion = ConexionDB.getInstance().getConnection(); PreparedStatement ps = conexion.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", rs.getInt("id_cargo"));
                item.put("nombre", rs.getString("nombre"));
                lista.add(item);
            }
        } catch (Exception e) {
            System.err.println("Error listar cargos: " + e.getMessage());
        }
        return lista;
    }

    @Override
    public ArrayList<Map<String, Object>> listarDocumentos() {
        ArrayList<Map<String, Object>> lista = new ArrayList<>();
        String sql = "SELECT id_documento, nombre FROM documento WHERE estado = 'Activo' ORDER BY nombre";
        try (Connection conexion = ConexionDB.getInstance().getConnection(); PreparedStatement ps = conexion.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", rs.getInt("id_documento"));
                item.put("nombre", rs.getString("nombre"));
                lista.add(item);
            }
        } catch (Exception e) {
            System.err.println("Error listar documentos: " + e.getMessage());
        }
        return lista;
    }

    @Override
    public String agregarTranbajador(Trabajador t, String usuario, String contrasena, String usuarioLogueado) {
        String sql = "SELECT public.fn_insertar_trabajador_completo(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conexion = ConexionDB.getInstance().getConnection(); PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, t.getNombre());
            ps.setString(2, t.getApellido_paterno());
            ps.setString(3, t.getApellido_materno());
            ps.setString(4, t.getCelular());
            ps.setString(5, t.getCorreo());
            ps.setString(6, t.getDireccion());
            ps.setString(7, t.getNumeroDocumento());
            ps.setString(8, t.getDocumento());
            ps.setString(9, t.getCargo());
            ps.setString(10, t.getEstado());
            ps.setString(11, usuarioLogueado);
            if (usuario != null && !usuario.trim().isEmpty() && contrasena != null && !contrasena.trim().isEmpty()) {
                ps.setString(12, usuario.trim());
                ps.setString(13, contrasena);
            } else {
                ps.setNull(12, java.sql.Types.VARCHAR);
                ps.setNull(13, java.sql.Types.VARCHAR);
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        } catch (Exception e) {
            System.err.println("Error en agregarTrabajador: " + e.getMessage());
            e.printStackTrace();
            return "ERROR_DB: " + e.getMessage();
        }
        return "ERROR_DESCONOCIDO";
    }

    @Override
    public String editarTrabajador(Trabajador t, String usuarioLogueado, String username, String password) {
        String sql = "SELECT public.fn_editar_trabajador_completo(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conexion = ConexionDB.getInstance().getConnection(); PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setString(1, t.getNumeroDocumento());
            ps.setString(2, t.getNombre());
            ps.setString(3, t.getApellido_paterno());
            ps.setString(4, t.getApellido_materno());
            ps.setString(5, t.getCelular());
            ps.setString(6, t.getCorreo());
            ps.setString(7, t.getDireccion());
            ps.setString(8, t.getCargo());
            ps.setString(9, t.getEstado());
            ps.setString(10, usuarioLogueado);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String resultado = rs.getString(1);
                    System.out.println("Resultado real desde la BD: [" + resultado + "]");
                    return resultado;
                }
            }
            return "NO_RETORNO";

        } catch (Exception e) {
            System.err.println("Error en editarTrabajador: " + e.getMessage());
            e.printStackTrace();
            return "ERROR_DB: " + e.getMessage();
        }
    }

    @Override
    public Map<String, Object> obtenerPerfilPorUsuario(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        String sql = "SELECT u.id_usuario, u.usuario, t.id_trabajador, t.nro_documento, " +
                "t.nombre, t.apellido_paterno, t.apellido_materno, t.celular, t.correo, " +
                "t.direccion, t.estado, t.foto_perfil, " +
                "COALESCE(c.nombre, '') AS cargo_nombre, " +
                "COALESCE(r.nombre, c.nombre, '') AS rol_nombre " +
                "FROM public.usuario u " +
                "JOIN public.trabajador t ON u.id_trabajador = t.id_trabajador " +
                "LEFT JOIN public.cargo c ON t.id_cargo = c.id_cargo " +
                "LEFT JOIN public.rol r ON u.id_rol = r.id_rol " +
                "WHERE u.usuario = ? LIMIT 1";

        try (Connection conexion = ConexionDB.getInstance().getConnection()) {
            asegurarColumnaFotoPerfil(conexion);
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setString(1, username.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Map<String, Object> perfil = new LinkedHashMap<>();
                        perfil.put("idTrabajador", rs.getInt("id_trabajador"));
                        perfil.put("username", rs.getString("usuario"));
                        perfil.put("numeroDocumento", rs.getString("nro_documento"));
                        perfil.put("nombre", valorSeguro(rs.getString("nombre")));
                        perfil.put("apellido_paterno", valorSeguro(rs.getString("apellido_paterno")));
                        perfil.put("apellido_materno", valorSeguro(rs.getString("apellido_materno")));
                        perfil.put("celular", valorSeguro(rs.getString("celular")));
                        perfil.put("correo", valorSeguro(rs.getString("correo")));
                        perfil.put("direccion", valorSeguro(rs.getString("direccion")));
                        perfil.put("cargo", valorSeguro(rs.getString("cargo_nombre")));
                        perfil.put("rol", valorSeguro(rs.getString("rol_nombre")));
                        perfil.put("estado", valorSeguro(rs.getString("estado")));
                        perfil.put("fotoPerfil", rs.getString("foto_perfil"));
                        return perfil;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error en obtenerPerfilPorUsuario: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public Map<String, Object> actualizarMiPerfil(String username, String celular, String direccion) {
        Map<String, Object> resp = new LinkedHashMap<>();
        if (username == null || username.isBlank()) {
            resp.put("ok", false);
            resp.put("codigo", "NO_AUTENTICADO");
            resp.put("mensaje", "No se identificó al usuario en sesión.");
            return resp;
        }

        String nuevoCelular = celular != null ? celular.trim() : "";
        String nuevaDireccion = direccion != null ? direccion.trim() : "";

        try (Connection con = ConexionDB.getInstance().getConnection()) {
            asegurarColumnaFotoPerfil(con);
            boolean prevAutoCommit = con.getAutoCommit();
            con.setAutoCommit(false);

            try {
                Integer idUsuario = null;
                Integer idTrabajador = null;
                String dni = "";
                String celularAnterior = "";
                String direccionAnterior = "";

                String sqlSelect = "SELECT u.id_usuario, t.id_trabajador, t.nro_documento, t.celular, t.direccion " +
                        "FROM public.usuario u " +
                        "JOIN public.trabajador t ON u.id_trabajador = t.id_trabajador " +
                        "WHERE u.usuario = ? LIMIT 1";
                try (PreparedStatement ps = con.prepareStatement(sqlSelect)) {
                    ps.setString(1, username.trim());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            idUsuario = rs.getInt("id_usuario");
                            idTrabajador = rs.getInt("id_trabajador");
                            dni = valorSeguro(rs.getString("nro_documento"));
                            celularAnterior = valorSeguro(rs.getString("celular"));
                            direccionAnterior = valorSeguro(rs.getString("direccion"));
                        }
                    }
                }

                if (idUsuario == null || idTrabajador == null) {
                    con.rollback();
                    resp.put("ok", false);
                    resp.put("codigo", "NO_ENCONTRADO");
                    resp.put("mensaje", "No se encontró el perfil del trabajador.");
                    return resp;
                }

                boolean cambioCelular = !celularAnterior.equals(nuevoCelular);
                boolean cambioDireccion = !direccionAnterior.equals(nuevaDireccion);

                if (!cambioCelular && !cambioDireccion) {
                    con.rollback();
                    resp.put("ok", false);
                    resp.put("codigo", "SIN_CAMBIOS");
                    resp.put("mensaje", "No se detectaron cambios en tus datos personales.");
                    return resp;
                }

                // Solo se permite actualizar celular y direccion desde Mi Perfil
                String sqlUpdate = "UPDATE public.trabajador SET celular = ?, direccion = ? WHERE id_trabajador = ?";
                try (PreparedStatement ps = con.prepareStatement(sqlUpdate)) {
                    ps.setString(1, nuevoCelular);
                    ps.setString(2, nuevaDireccion);
                    ps.setInt(3, idTrabajador);
                    ps.executeUpdate();
                }

                List<String> camposCambiados = new ArrayList<>();
                List<String> antes = new ArrayList<>();
                List<String> despues = new ArrayList<>();

                if (cambioCelular) {
                    camposCambiados.add("celular");
                    antes.add("Celular: " + (celularAnterior.isEmpty() ? "Sin registrar" : celularAnterior));
                    despues.add("Celular: " + nuevoCelular);
                }
                if (cambioDireccion) {
                    camposCambiados.add("dirección");
                    antes.add("Dirección: " + (direccionAnterior.isEmpty() ? "Sin registrar" : direccionAnterior));
                    despues.add("Dirección: " + nuevaDireccion);
                }

                String descripcion = "Actualización de perfil personal (" + String.join(", ", camposCambiados) + ") — DNI: " + dni;
                registrarAuditoriaPerfil(
                        con,
                        idUsuario,
                        idTrabajador,
                        descripcion,
                        String.join(" | ", antes),
                        String.join(" | ", despues)
                );

                con.commit();
                resp.put("ok", true);
                resp.put("codigo", "ACTUALIZADO");
                resp.put("mensaje", "Tus datos personales fueron actualizados correctamente.");
                resp.put("celular", nuevoCelular);
                resp.put("direccion", nuevaDireccion);
                return resp;
            } catch (Exception txEx) {
                con.rollback();
                throw txEx;
            } finally {
                con.setAutoCommit(prevAutoCommit);
            }
        } catch (Exception e) {
            System.err.println("Error en actualizarMiPerfil: " + e.getMessage());
            e.printStackTrace();
            resp.put("ok", false);
            resp.put("codigo", "ERROR_INTERNO");
            resp.put("mensaje", "Error al actualizar el perfil: " + e.getMessage());
            return resp;
        }
    }

    @Override
    public Map<String, Object> actualizarFotoPerfil(String username, String fotoBase64) {
        Map<String, Object> resp = new LinkedHashMap<>();
        if (username == null || username.isBlank()) {
            resp.put("ok", false);
            resp.put("codigo", "NO_AUTENTICADO");
            resp.put("mensaje", "No se identificó al usuario en sesión.");
            return resp;
        }

        String fotoLimpia = (fotoBase64 != null && !fotoBase64.isBlank()) ? fotoBase64.trim() : null;

        try (Connection con = ConexionDB.getInstance().getConnection()) {
            asegurarColumnaFotoPerfil(con);
            boolean prevAutoCommit = con.getAutoCommit();
            con.setAutoCommit(false);

            try {
                Integer idUsuario = null;
                Integer idTrabajador = null;
                String dni = "";
                String fotoAnterior = null;

                String sqlSelect = "SELECT u.id_usuario, t.id_trabajador, t.nro_documento, t.foto_perfil " +
                        "FROM public.usuario u " +
                        "JOIN public.trabajador t ON u.id_trabajador = t.id_trabajador " +
                        "WHERE u.usuario = ? LIMIT 1";
                try (PreparedStatement ps = con.prepareStatement(sqlSelect)) {
                    ps.setString(1, username.trim());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            idUsuario = rs.getInt("id_usuario");
                            idTrabajador = rs.getInt("id_trabajador");
                            dni = valorSeguro(rs.getString("nro_documento"));
                            fotoAnterior = rs.getString("foto_perfil");
                        }
                    }
                }

                if (idUsuario == null || idTrabajador == null) {
                    con.rollback();
                    resp.put("ok", false);
                    resp.put("codigo", "NO_ENCONTRADO");
                    resp.put("mensaje", "No se encontró el perfil del trabajador.");
                    return resp;
                }

                String sqlUpdate = "UPDATE public.trabajador SET foto_perfil = ? WHERE id_trabajador = ?";
                try (PreparedStatement ps = con.prepareStatement(sqlUpdate)) {
                    if (fotoLimpia == null) {
                        ps.setNull(1, java.sql.Types.VARCHAR);
                    } else {
                        ps.setString(1, fotoLimpia);
                    }
                    ps.setInt(2, idTrabajador);
                    ps.executeUpdate();
                }

                boolean teniaFoto = fotoAnterior != null && !fotoAnterior.isBlank();
                String valorAntes = teniaFoto ? "Foto de perfil: Registrada" : "Foto de perfil: Sin foto";
                String valorDespues = fotoLimpia != null ? "Foto de perfil: Actualizada" : "Foto de perfil: Eliminada (sin foto)";
                String descripcion = (fotoLimpia != null
                        ? "Actualización de foto de perfil — DNI: "
                        : "Eliminación de foto de perfil — DNI: ") + dni;

                registrarAuditoriaPerfil(con, idUsuario, idTrabajador, descripcion, valorAntes, valorDespues);

                con.commit();
                resp.put("ok", true);
                resp.put("codigo", "FOTO_ACTUALIZADA");
                resp.put("mensaje", fotoLimpia != null
                        ? "Foto de perfil actualizada correctamente."
                        : "Foto de perfil eliminada correctamente.");
                resp.put("fotoPerfil", fotoLimpia);
                return resp;
            } catch (Exception txEx) {
                con.rollback();
                throw txEx;
            } finally {
                con.setAutoCommit(prevAutoCommit);
            }
        } catch (Exception e) {
            System.err.println("Error en actualizarFotoPerfil: " + e.getMessage());
            e.printStackTrace();
            resp.put("ok", false);
            resp.put("codigo", "ERROR_INTERNO");
            resp.put("mensaje", "Error al guardar la foto de perfil: " + e.getMessage());
            return resp;
        }
    }

    private void registrarAuditoriaPerfil(Connection con, int idUsuario, int idTrabajador,
                                          String descripcion, String datosAnteriores, String datosNuevos) throws Exception {
        int idAuditoria = 0;
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO public.auditoria DEFAULT VALUES RETURNING id_auditoria");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                idAuditoria = rs.getInt(1);
            }
        }
        if (idAuditoria > 0) {
            String sqlDet = "INSERT INTO public.detalle_auditoria " +
                    "(id_auditoria, id_usuario, tabla_afectada, id_registro, tipo_accion, descripcion, datos_anteriores, datos_nuevos) " +
                    "VALUES (?, ?, 'trabajador', ?, 'UPDATE', ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(sqlDet)) {
                ps.setInt(1, idAuditoria);
                ps.setInt(2, idUsuario);
                ps.setInt(3, idTrabajador);
                ps.setString(4, descripcion);
                ps.setString(5, datosAnteriores);
                ps.setString(6, datosNuevos);
                ps.executeUpdate();
            }
        }
    }

    private String valorSeguro(String valor) {
        return valor != null ? valor.trim() : "";
    }

}
