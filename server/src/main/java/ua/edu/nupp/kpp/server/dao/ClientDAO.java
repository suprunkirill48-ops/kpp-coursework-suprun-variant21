package ua.edu.nupp.kpp.server.dao;

import ua.edu.nupp.kpp.server.model.Client;
import ua.edu.nupp.kpp.server.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ClientDAO {

    private static final String COLUMNS =
            "client_id, full_name, phone, email, address, registration_date";

    public void add(Client c) throws SQLException {
        String sql = "INSERT INTO client(full_name, phone, email, address, registration_date) "
                + "VALUES(?,?,?,?,?)";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            bind(p, c);
            p.executeUpdate();
        }
    }

    public List<Client> getAll() throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM client ORDER BY client_id";
        List<Client> list = new ArrayList<>();
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public Client getById(long id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM client WHERE client_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setLong(1, id);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void update(Client c) throws SQLException {
        String sql = "UPDATE client SET full_name=?, phone=?, email=?, address=?, "
                + "registration_date=? WHERE client_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            bind(p, c);
            p.setLong(6, c.getId());
            p.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM client WHERE client_id=?";
        try (Connection cn = DBUtil.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {
            p.setLong(1, id);
            p.executeUpdate();
        }
    }

    private static void bind(PreparedStatement p, Client c) throws SQLException {
        p.setString(1, c.getFullName());
        p.setString(2, c.getPhone());
        p.setString(3, c.getEmail());
        p.setString(4, c.getAddress());
        p.setObject(5, c.getRegistrationDate());
    }

    private static Client map(ResultSet rs) throws SQLException {
        return new Client(
                rs.getLong("client_id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getString("address"),
                rs.getObject("registration_date", LocalDate.class));
    }
}
