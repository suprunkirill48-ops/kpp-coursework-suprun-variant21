package ua.edu.nupp.kpp.server.dao;

import ua.edu.nupp.kpp.server.model.DeliveryOrder;
import ua.edu.nupp.kpp.server.model.OrderStatus;
import ua.edu.nupp.kpp.server.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DeliveryOrderDAO {

    private static final String COLUMNS =
            "order_id, shipment_id, courier_id, origin_address, destination_address, "
                    + "created_at, assigned_at, delivered_at, status";

    public void add(DeliveryOrder o) throws SQLException {
        String sql = "INSERT INTO delivery_order(shipment_id, courier_id, origin_address, "
                + "destination_address, created_at, assigned_at, delivered_at, status) "
                + "VALUES(?,?,?,?,?,?,?,?)";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            bind(p, o);
            p.executeUpdate();
        }
    }

    public List<DeliveryOrder> getAll() throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM delivery_order ORDER BY order_id";
        List<DeliveryOrder> list = new ArrayList<>();
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public DeliveryOrder getById(long id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM delivery_order WHERE order_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setLong(1, id);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Вузька операція доступу: знайти замовлення за відправленням (зв'язок 1:1). */
    public DeliveryOrder getByShipmentId(long shipmentId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM delivery_order WHERE shipment_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setLong(1, shipmentId);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void update(DeliveryOrder o) throws SQLException {
        String sql = "UPDATE delivery_order SET shipment_id=?, courier_id=?, origin_address=?, "
                + "destination_address=?, created_at=?, assigned_at=?, delivered_at=?, status=? "
                + "WHERE order_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            bind(p, o);
            p.setLong(9, o.getId());
            p.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM delivery_order WHERE order_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setLong(1, id);
            p.executeUpdate();
        }
    }

    /** Змінює лише стан. Правила переходів перевіряє Service. */
    public void updateState(long id, OrderStatus status) throws SQLException {
        String sql = "UPDATE delivery_order SET status=? WHERE order_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setString(1, status.name());
            p.setLong(2, id);
            p.executeUpdate();
        }
    }

    /**
     * Змінює стан і часові мітки. Якщо мітка дорівнює null, значення в БД
     * залишається без змін.
     */
    public void updateState(long id, OrderStatus status,
                            LocalDateTime assignedAt, LocalDateTime deliveredAt)
            throws SQLException {
        String sql = "UPDATE delivery_order SET status=?, "
                + "assigned_at=COALESCE(?, assigned_at), "
                + "delivered_at=COALESCE(?, delivered_at) WHERE order_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setString(1, status.name());
            p.setObject(2, assignedAt);
            p.setObject(3, deliveredAt);
            p.setLong(4, id);
            p.executeUpdate();
        }
    }

    private static void bind(PreparedStatement p, DeliveryOrder o) throws SQLException {
        p.setLong(1, o.getShipmentId());
        p.setObject(2, o.getCourierId());
        p.setString(3, o.getOriginAddress());
        p.setString(4, o.getDestinationAddress());
        p.setObject(5, o.getCreatedAt());
        p.setObject(6, o.getAssignedAt());
        p.setObject(7, o.getDeliveredAt());
        p.setString(8, o.getStatus().name());
    }

    private static DeliveryOrder map(ResultSet rs) throws SQLException {
        return new DeliveryOrder(
                rs.getLong("order_id"),
                rs.getLong("shipment_id"),
                rs.getObject("courier_id", Long.class),
                rs.getString("origin_address"),
                rs.getString("destination_address"),
                rs.getObject("created_at", LocalDateTime.class),
                rs.getObject("assigned_at", LocalDateTime.class),
                rs.getObject("delivered_at", LocalDateTime.class),
                OrderStatus.valueOf(rs.getString("status")));
    }
}
