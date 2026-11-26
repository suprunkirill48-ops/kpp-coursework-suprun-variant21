package ua.edu.nupp.kpp.server.model;

/**
 * Стани життєвого циклу замовлення доставки:
 * СТВОРЕНО -> ПРИЗНАЧЕНО -> В_ДОРОЗІ -> ДОСТАВЛЕНО.
 * У MySQL зберігається ім'я константи (name()).
 */
public enum OrderStatus {
    CREATED("СТВОРЕНО"),
    ASSIGNED("ПРИЗНАЧЕНО"),
    IN_TRANSIT("В_ДОРОЗІ"),
    DELIVERED("ДОСТАВЛЕНО");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
