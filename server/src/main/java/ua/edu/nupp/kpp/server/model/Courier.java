package ua.edu.nupp.kpp.server.model;

public class Courier {

    private Long id;
    private String fullName;
    private String phone;
    private String transportType;
    private boolean available;
    private Double rating;

    public Courier() {
    }

    public Courier(Long id,
                   String fullName,
                   String phone,
                   String transportType,
                   boolean available,
                   Double rating) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
        this.transportType = transportType;
        this.available = available;
        this.rating = rating;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getTransportType() {
        return transportType;
    }

    public void setTransportType(String transportType) {
        this.transportType = transportType;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }
}
