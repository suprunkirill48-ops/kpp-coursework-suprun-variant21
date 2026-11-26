package ua.edu.nupp.kpp.server;

/** Результат розрахунку інтегрального показника замовлення. */
public class RiskResult {

    private final long orderId;
    private final double f1;
    private final double f2;
    private final double f3;
    private final double riskIndex;

    public RiskResult(long orderId, double f1, double f2, double f3, double riskIndex) {
        this.orderId = orderId;
        this.f1 = f1;
        this.f2 = f2;
        this.f3 = f3;
        this.riskIndex = riskIndex;
    }

    public long getOrderId() {
        return orderId;
    }

    public double getF1() {
        return f1;
    }

    public double getF2() {
        return f2;
    }

    public double getF3() {
        return f3;
    }

    public double getRiskIndex() {
        return riskIndex;
    }
}
