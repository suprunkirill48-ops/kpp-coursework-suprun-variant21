package ua.edu.nupp.kpp.server.dao;

import ua.edu.nupp.kpp.server.model.Shipment;
import ua.edu.nupp.kpp.server.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ShipmentDAO {

    private static final String COLUMNS =
            "shipment_id, client_id, description, weight, declared_value, fragile";

    public void add(Shipment s) throws SQLException {
        String sql = "INSERT INTO shipment(client_id, description, weight, declared_value, fragile) "
                + "VALUES(?,?,?,?,?)";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            bind(p, s);
            p.executeUpdate();
        }
    }

    public List<Shipment> getAll() throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM shipment ORDER BY shipment_id";
        List<Shipment> list = new ArrayList<>();
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public Shipment getById(long id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM shipment WHERE shipment_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setLong(1, id);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void update(Shipment s) throws SQLException {
        String sql = "UPDATE shipment SET client_id=?, description=?, weight=?, "
                + "declared_value=?, fragile=? WHERE shipment_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            bind(p, s);
            p.setLong(6, s.getId());
            p.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM shipment WHERE shipment_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setLong(1, id);
            p.executeUpdate();
        }
    }

    private static void bind(PreparedStatement p, Shipment s) throws SQLException {
        p.setLong(1, s.getClientId());
        p.setString(2, s.getDescription());
        p.setDouble(3, s.getWeight());
        p.setObject(4, s.getDeclaredValue());
        p.setBoolean(5, s.isFragile());
    }

    private static Shipment map(ResultSet rs) throws SQLException {
        return new Shipment(
                rs.getLong("shipment_id"),
                rs.getLong("client_id"),
                rs.getString("description"),
                rs.getDouble("weight"),
                rs.getObject("declared_value", Double.class),
                rs.getBoolean("fragile"));
    }
}
