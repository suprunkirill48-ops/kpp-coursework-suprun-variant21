
package ua.edu.nupp.kpp.client.model;

public class Shipment {

    private Long id;
    private long clientId;
    private String description;
    private double weight;
    private Double declaredValue;
    private boolean fragile;

    public Shipment() {
    }

    public Shipment(Long id,
                    long clientId,
                    String description,
                    double weight,
                    Double declaredValue,
                    boolean fragile) {
        this.id = id;
        this.clientId = clientId;
        this.description = description;
        this.weight = weight;
        this.declaredValue = declaredValue;
        this.fragile = fragile;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getClientId() {
        return clientId;
    }

    public void setClientId(long clientId) {
        this.clientId = clientId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    public Double getDeclaredValue() {
        return declaredValue;
    }

    public void setDeclaredValue(Double declaredValue) {
        this.declaredValue = declaredValue;
    }

    public boolean isFragile() {
        return fragile;
    }

    public void setFragile(boolean fragile) {
        this.fragile = fragile;
    }
}
