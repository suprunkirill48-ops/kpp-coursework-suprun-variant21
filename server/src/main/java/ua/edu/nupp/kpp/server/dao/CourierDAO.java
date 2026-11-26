package ua.edu.nupp.kpp.server.dao;

import ua.edu.nupp.kpp.server.model.Courier;
import ua.edu.nupp.kpp.server.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CourierDAO {

    private static final String COLUMNS =
            "courier_id, full_name, phone, transport_type, is_available, rating";

    public void add(Courier c) throws SQLException {
        String sql = "INSERT INTO courier(full_name, phone, transport_type, is_available, rating) "
                + "VALUES(?,?,?,?,?)";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            bind(p, c);
            p.executeUpdate();
        }
    }

    public List<Courier> getAll() throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM courier ORDER BY courier_id";
        List<Courier> list = new ArrayList<>();
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public Courier getById(long id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM courier WHERE courier_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setLong(1, id);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void update(Courier c) throws SQLException {
        String sql = "UPDATE courier SET full_name=?, phone=?, transport_type=?, "
                + "is_available=?, rating=? WHERE courier_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            bind(p, c);
            p.setLong(6, c.getId());
            p.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM courier WHERE courier_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setLong(1, id);
            p.executeUpdate();
        }
    }

    private static void bind(PreparedStatement p, Courier c) throws SQLException {
        p.setString(1, c.getFullName());
        p.setString(2, c.getPhone());
        p.setString(3, c.getTransportType());
        p.setBoolean(4, c.isAvailable());
        p.setObject(5, c.getRating());
    }

    private static Courier map(ResultSet rs) throws SQLException {
        return new Courier(
                rs.getLong("courier_id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getString("transport_type"),
                rs.getBoolean("is_available"),
                rs.getObject("rating", Double.class));
    }
}
