package multiservicioRafael.invenatario.repository;

import multiservicioRafael.invenatario.config.ConexionDB;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import multiservicioRafael.invenatario.repository.Interfaces.CompraDaoInterface;

public class CompraDao implements CompraDaoInterface {

    @Override
    public List<Map<String, Object>> listarCompras() {
        List<Map<String, Object>> lista = new ArrayList<>();
        String sql = "SELECT o.id_oper_compra, " +
                "to_char((o.fec_compra AT TIME ZONE 'UTC') AT TIME ZONE 'America/Lima', 'YYYY-MM-DD\"T\"HH24:MI:SS\"-05:00\"') AS fec_compra_lima, " +
                "o.tot_pago, " +
                "p.nombre_empresa AS nombre_proveedor, p.ruc AS ruc_proveedor, " +
                "COUNT(d.id_det_compra) AS cantidad_items " +
                "FROM operacion_compra o " +
                "LEFT JOIN det_compra_rep d ON d.id_oper_compra = o.id_oper_compra " +
                "LEFT JOIN proveedor p ON p.id_proveedor = d.id_proveedor " +
                "GROUP BY o.id_oper_compra, o.fec_compra, o.tot_pago, p.nombre_empresa, p.ruc " +
                "ORDER BY o.fec_compra DESC";

        try (Connection conn = ConexionDB.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Map<String, Object> fila = new HashMap<>();
                fila.put("id_oper_compra", rs.getInt("id_oper_compra"));
                fila.put("fec_compra", rs.getString("fec_compra_lima") != null ? rs.getString("fec_compra_lima") : "");
                fila.put("nombre_proveedor", rs.getString("nombre_proveedor"));
                fila.put("ruc_proveedor", rs.getString("ruc_proveedor"));
                fila.put("cantidad_items", rs.getInt("cantidad_items"));
                fila.put("tot_pago", rs.getBigDecimal("tot_pago"));
                lista.add(fila);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return lista;
    }

    @Override
    public List<Map<String, Object>> obtenerDetalle(int idOperCompra) {
        List<Map<String, Object>> lista = new ArrayList<>();
        String sql = "SELECT r.nombre AS nombre_repuesto, d.num_cantidad, d.precio_compra, " +
                "(d.num_cantidad * d.precio_compra) AS subtotal " +
                "FROM det_compra_rep d " +
                "JOIN repuesto r ON r.id_repuesto = d.id_repuesto " +
                "WHERE d.id_oper_compra = ?";

        try (Connection conn = ConexionDB.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idOperCompra);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> fila = new HashMap<>();
                    fila.put("nombre_repuesto", rs.getString("nombre_repuesto"));
                    fila.put("cantidad", rs.getInt("num_cantidad"));
                    fila.put("precio_compra", rs.getBigDecimal("precio_compra"));
                    fila.put("subtotal", rs.getBigDecimal("subtotal"));
                    lista.add(fila);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return lista;
    }

    @Override
    public List<Map<String, Object>> listarDetalleParaExport(List<Integer> idsOperCompra) {
        List<Map<String, Object>> lista = new ArrayList<>();
        if (idsOperCompra == null || idsOperCompra.isEmpty()) {
            return lista;
        }

        String sql = "SELECT o.id_oper_compra, " +
                "to_char((o.fec_compra AT TIME ZONE 'UTC') AT TIME ZONE 'America/Lima', 'DD/MM/YYYY HH24:MI') AS fec_compra_lima, " +
                "p.nombre_empresa AS nombre_proveedor, p.ruc AS ruc_proveedor, " +
                "r.nombre AS nombre_repuesto, d.num_cantidad AS cantidad, d.precio_compra, " +
                "(d.num_cantidad * d.precio_compra) AS subtotal " +
                "FROM operacion_compra o " +
                "JOIN det_compra_rep d ON d.id_oper_compra = o.id_oper_compra " +
                "JOIN repuesto r ON r.id_repuesto = d.id_repuesto " +
                "JOIN proveedor p ON p.id_proveedor = d.id_proveedor " +
                "WHERE o.id_oper_compra = ANY(?) " +
                "ORDER BY o.fec_compra DESC, o.id_oper_compra, r.nombre";

        try (Connection conn = ConexionDB.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            Integer[] idsArray = idsOperCompra.toArray(new Integer[0]);
            ps.setArray(1, conn.createArrayOf("integer", idsArray));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> fila = new HashMap<>();
                    fila.put("id_oper_compra", rs.getInt("id_oper_compra"));
                    fila.put("fec_compra", rs.getString("fec_compra_lima") != null ? rs.getString("fec_compra_lima") : "");
                    fila.put("nombre_proveedor", rs.getString("nombre_proveedor"));
                    fila.put("ruc_proveedor", rs.getString("ruc_proveedor"));
                    fila.put("nombre_repuesto", rs.getString("nombre_repuesto"));
                    fila.put("cantidad", rs.getInt("cantidad"));
                    fila.put("precio_compra", rs.getBigDecimal("precio_compra"));
                    fila.put("subtotal", rs.getBigDecimal("subtotal"));
                    lista.add(fila);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return lista;
    }

    @Override
    public String registrarCompra(String rucProveedor, List<Map<String, Object>> items, Connection conn) throws SQLException {

        int idProveedor = 0;
        String nombreProveedor = "";
        String sqlFindProveedor = "SELECT id_proveedor, nombre_empresa FROM proveedor WHERE trim(ruc) = trim(?) LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sqlFindProveedor)) {
            ps.setString(1, rucProveedor);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    idProveedor = rs.getInt("id_proveedor");
                    nombreProveedor = rs.getString("nombre_empresa") != null ? rs.getString("nombre_empresa").trim() : "";
                } else {
                    throw new SQLException("Proveedor con RUC " + rucProveedor + " no encontrado");
                }
            }
        }

        BigDecimal totPago = BigDecimal.ZERO;
        List<String> resumenAntes = new ArrayList<>();
        List<String> resumenDespues = new ArrayList<>();

        String sqlStockPrevio = "SELECT cantidad FROM repuesto WHERE nombre = ? LIMIT 1";
        for (Map<String, Object> item : items) {
            String nombreRep = (String) item.get("nombre_repuesto");
            BigDecimal precio = new BigDecimal(item.get("precio_compra").toString());
            int cantidad = ((Number) item.get("cantidad")).intValue();
            totPago = totPago.add(precio.multiply(BigDecimal.valueOf(cantidad)));

            int stockPrevio = 0;
            try (PreparedStatement psStock = conn.prepareStatement(sqlStockPrevio)) {
                psStock.setString(1, nombreRep);
                try (ResultSet rsStock = psStock.executeQuery()) {
                    if (rsStock.next()) {
                        stockPrevio = rsStock.getInt("cantidad");
                    }
                }
            }
            resumenAntes.add(nombreRep + ": " + stockPrevio + " uds");
            resumenDespues.add(nombreRep + ": " + (stockPrevio + cantidad) + " uds (+" + cantidad + " a S/ " + precio.setScale(2, java.math.RoundingMode.HALF_UP) + ")");
        }

        String sqlCompra = "INSERT INTO operacion_compra (fec_compra, tot_pago) VALUES (NOW(), ?) RETURNING id_oper_compra";
        int idOperCompra;
        try (PreparedStatement ps = conn.prepareStatement(sqlCompra, Statement.RETURN_GENERATED_KEYS)) {
            ps.setBigDecimal(1, totPago);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    idOperCompra = rs.getInt(1);
                } else {
                    throw new SQLException("No se pudo obtener el ID de la operación de compra");
                }
            }
        }

        String sqlDetalle = "INSERT INTO det_compra_rep (id_oper_compra, id_repuesto, id_proveedor, num_cantidad, precio_compra) " +
                "VALUES (?, (SELECT id_repuesto FROM repuesto WHERE nombre = ? LIMIT 1), ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sqlDetalle)) {
            for (Map<String, Object> item : items) {
                ps.setInt(1, idOperCompra);
                ps.setString(2, (String) item.get("nombre_repuesto"));
                ps.setInt(3, idProveedor);
                ps.setInt(4, ((Number) item.get("cantidad")).intValue());
                ps.setBigDecimal(5, new BigDecimal(item.get("precio_compra").toString()));
                ps.addBatch();
            }
            ps.executeBatch();
        }

        String sqlActualizarStock = "UPDATE repuesto SET cantidad = cantidad + ? " +
                "WHERE id_repuesto = (SELECT id_repuesto FROM repuesto WHERE nombre = ? LIMIT 1)";

        try (PreparedStatement ps = conn.prepareStatement(sqlActualizarStock)) {
            for (Map<String, Object> item : items) {
                ps.setInt(1, ((Number) item.get("cantidad")).intValue());
                ps.setString(2, (String) item.get("nombre_repuesto"));
                ps.addBatch();
            }
            ps.executeBatch();
        }

        // Registrar auditoría de la compra usando el usuario en sesión (X-User-Logged)
        String usuarioLogueado = UsuarioLogeado.getUsuario();
        if (usuarioLogueado != null && !usuarioLogueado.isBlank()) {
            Integer idUsuario = null;
            try (PreparedStatement psUsr = conn.prepareStatement(
                    "SELECT id_usuario FROM public.usuario WHERE usuario = ? LIMIT 1")) {
                psUsr.setString(1, usuarioLogueado.trim());
                try (ResultSet rsUsr = psUsr.executeQuery()) {
                    if (rsUsr.next()) {
                        idUsuario = rsUsr.getInt("id_usuario");
                    }
                }
            }

            if (idUsuario != null) {
                int idAuditoria = 0;
                try (PreparedStatement psAud = conn.prepareStatement(
                        "INSERT INTO public.auditoria DEFAULT VALUES RETURNING id_auditoria");
                     ResultSet rsAud = psAud.executeQuery()) {
                    if (rsAud.next()) {
                        idAuditoria = rsAud.getInt(1);
                    }
                }

                if (idAuditoria > 0) {
                    String totalStr = totPago.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
                    String descripcion = "Se registró la compra #" + idOperCompra
                            + " al proveedor " + nombreProveedor
                            + " (RUC: " + rucProveedor.trim() + ") por S/ " + totalStr;
                    String datosAnteriores = "Stock previo -> " + String.join(" | ", resumenAntes);
                    String datosNuevos = "Total: S/ " + totalStr + " | Stock actualizado -> " + String.join(" | ", resumenDespues);

                    try (PreparedStatement psDet = conn.prepareStatement(
                            "INSERT INTO public.detalle_auditoria " +
                            "(id_auditoria, id_usuario, tabla_afectada, id_registro, tipo_accion, descripcion, datos_anteriores, datos_nuevos) " +
                            "VALUES (?, ?, 'compra', ?, 'INSERT', ?, ?, ?)")) {
                        psDet.setInt(1, idAuditoria);
                        psDet.setInt(2, idUsuario);
                        psDet.setInt(3, idOperCompra);
                        psDet.setString(4, descripcion);
                        psDet.setString(5, datosAnteriores);
                        psDet.setString(6, datosNuevos);
                        psDet.executeUpdate();
                    }
                }
            }
        }

        return "COMPRA_REGISTRADA";
    }
}