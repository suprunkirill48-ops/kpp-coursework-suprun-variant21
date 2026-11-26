package ua.edu.nupp.kpp.server.service;

import ua.edu.nupp.kpp.server.dao.ClientDAO;
import ua.edu.nupp.kpp.server.dao.ShipmentDAO;
import ua.edu.nupp.kpp.server.model.Shipment;

import java.sql.SQLException;
import java.util.List;
import java.util.logging.Logger;

public class ShipmentService {

    private static final Logger LOG = Logger.getLogger(ShipmentService.class.getName());

    private final ShipmentDAO dao = new ShipmentDAO();
    private final ClientDAO clientDAO = new ClientDAO();

    public List<Shipment> getAll() throws SQLException {
        return dao.getAll();
    }

    public Shipment getById(long id) throws SQLException {
        return dao.getById(id);
    }

    public void add(Shipment s) throws SQLException {
        validate(s);
        requireClient(s.getClientId());
        dao.add(s);
        LOG.info("Додано відправлення");
    }

    public void update(Shipment s) throws SQLException {
        validate(s);
        requireClient(s.getClientId());
        if (s.getId() == null || dao.getById(s.getId()) == null) {
            throw new IllegalArgumentException("Відправлення не знайдено");
        }
        dao.update(s);
        LOG.info("Оновлено відправлення");
    }

    public void delete(long id) throws SQLException {
        dao.delete(id);
        LOG.info("Видалено відправлення");
    }

    static void validate(Shipment s) {
        if (s == null || s.getClientId() <= 0
                || s.getDescription() == null || s.getDescription().isBlank()) {
            throw new IllegalArgumentException("Некоректні основні дані відправлення");
        }
        if (s.getDescription().length() > 255) {
            throw new IllegalArgumentException("Занадто довгий опис відправлення");
        }
        if (s.getWeight() <= 0) {
            throw new IllegalArgumentException("Вага відправлення має бути більшою за 0");
        }
        if (s.getDeclaredValue() != null && s.getDeclaredValue() < 0) {
            throw new IllegalArgumentException("Заявлена вартість не може бути від'ємною");
        }
    }

    private void requireClient(long clientId) throws SQLException {
        if (clientDAO.getById(clientId) == null) {
            throw new IllegalArgumentException("Клієнта не знайдено");
        }
    }
}
