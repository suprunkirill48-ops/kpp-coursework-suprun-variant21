package ua.edu.nupp.kpp.server.service;

import ua.edu.nupp.kpp.server.dao.ClientDAO;
import ua.edu.nupp.kpp.server.model.Client;

import java.sql.SQLException;
import java.util.List;
import java.util.logging.Logger;

public class ClientService {

    private static final Logger LOG = Logger.getLogger(ClientService.class.getName());

    private final ClientDAO dao = new ClientDAO();

    public List<Client> getAll() throws SQLException {
        return dao.getAll();
    }

    public Client getById(long id) throws SQLException {
        return dao.getById(id);
    }

    public void add(Client c) throws SQLException {
        validate(c);
        dao.add(c);
        LOG.info("Додано клієнта");
    }

    public void update(Client c) throws SQLException {
        validate(c);
        if (c.getId() == null || dao.getById(c.getId()) == null) {
            throw new IllegalArgumentException("Клієнта не знайдено");
        }
        dao.update(c);
        LOG.info("Оновлено клієнта");
    }

    public void delete(long id) throws SQLException {
        dao.delete(id);
        LOG.info("Видалено клієнта");
    }

    static void validate(Client c) {
        if (c == null || blank(c.getFullName()) || blank(c.getPhone())) {
            throw new IllegalArgumentException("ПІБ і телефон клієнта є обов'язковими");
        }
        if (c.getFullName().length() > 150 || c.getPhone().length() > 20) {
            throw new IllegalArgumentException("Занадто довге ПІБ або телефон клієнта");
        }
        if (c.getEmail() != null && !c.getEmail().isBlank() && !c.getEmail().contains("@")) {
            throw new IllegalArgumentException("Некоректна електронна пошта клієнта");
        }
    }

    private static boolean blank(String v) {
        return v == null || v.isBlank();
    }
}
