package ua.edu.nupp.kpp.server.service;

import ua.edu.nupp.kpp.server.dao.CourierDAO;
import ua.edu.nupp.kpp.server.model.Courier;

import java.sql.SQLException;
import java.util.List;
import java.util.logging.Logger;

public class CourierService {

    private static final Logger LOG = Logger.getLogger(CourierService.class.getName());

    private final CourierDAO dao = new CourierDAO();

    public List<Courier> getAll() throws SQLException {
        return dao.getAll();
    }

    public Courier getById(long id) throws SQLException {
        return dao.getById(id);
    }

    public void add(Courier c) throws SQLException {
        validate(c);
        dao.add(c);
        LOG.info("Додано кур'єра");
    }

    public void update(Courier c) throws SQLException {
        validate(c);
        if (c.getId() == null || dao.getById(c.getId()) == null) {
            throw new IllegalArgumentException("Кур'єра не знайдено");
        }
        dao.update(c);
        LOG.info("Оновлено кур'єра");
    }

    public void delete(long id) throws SQLException {
        dao.delete(id);
        LOG.info("Видалено кур'єра");
    }

    static void validate(Courier c) {
        if (c == null || blank(c.getFullName()) || blank(c.getPhone())) {
            throw new IllegalArgumentException("ПІБ і телефон кур'єра є обов'язковими");
        }
        if (c.getFullName().length() > 150 || c.getPhone().length() > 20) {
            throw new IllegalArgumentException("Занадто довге ПІБ або телефон кур'єра");
        }
        if (c.getRating() != null && (c.getRating() < 0 || c.getRating() > 5)) {
            throw new IllegalArgumentException("Рейтинг кур'єра має бути в діапазоні 0..5");
        }
    }

    private static boolean blank(String v) {
        return v == null || v.isBlank();
    }
}
