package ua.edu.nupp.kpp.server;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Розрахунок інтегрального показника замовлення доставки:
 * I = 0,40·F1 + 0,35·F2 + 0,25·F3, усі фактори нормовано до діапазону 0..100.
 *
 * F1 — рівень сервісу/терміновість (за заявленою вартістю відправлення);
 * F2 — величина затримки доставки відносно нормативного часу;
 * F3 — чутливість вантажу (крихкість і вага).
 */
public final class RiskCalculator {

    public static final double W1 = 0.40;
    public static final double W2 = 0.35;
    public static final double W3 = 0.25;

    /** Нормативний час доставки, хв. */
    public static final long SLA_MINUTES = 60;
    /** Затримка, при якій F2 досягає 100, хв. */
    public static final double MAX_DELAY_MINUTES = 120.0;
    /** Заявлена вартість, при якій F1 досягає 100, грн. */
    public static final double MAX_DECLARED_VALUE = 10000.0;
    /** Внесок крихкості у F3. */
    public static final double FRAGILE_SCORE = 70.0;
    /** Внесок ваги у F3: балів на 1 кг, максимум 30. */
    public static final double WEIGHT_SCORE_PER_KG = 3.0;
    public static final double MAX_WEIGHT_SCORE = 30.0;

    private RiskCalculator() {
    }

    /** F1 = min(100; declaredValue / 10000 · 100); якщо вартість не задана — 0. */
    public static double factor1(Double declaredValue) {
        if (declaredValue == null) {
            return 0.0;
        }
        if (declaredValue < 0) {
            throw new IllegalArgumentException("Заявлена вартість не може бути від'ємною");
        }
        return clamp(declaredValue / MAX_DECLARED_VALUE * 100.0);
    }

    /** Затримка в хвилинах понад нормативний час (не менше 0). */
    public static long delayMinutes(LocalDateTime createdAt,
                                    LocalDateTime deliveredAt,
                                    LocalDateTime now) {
        if (createdAt == null) {
            throw new IllegalArgumentException("Не задано час створення замовлення");
        }
        LocalDateTime end = deliveredAt != null ? deliveredAt : now;
        if (end == null) {
            throw new IllegalArgumentException("Не задано поточний час");
        }
        long elapsed = Duration.between(createdAt, end).toMinutes();
        return Math.max(0, elapsed - SLA_MINUTES);
    }

    /** F2 = min(100; delayMinutes / 120 · 100). */
    public static double factor2(long delayMinutes) {
        if (delayMinutes < 0) {
            throw new IllegalArgumentException("Затримка не може бути від'ємною");
        }
        return clamp(delayMinutes / MAX_DELAY_MINUTES * 100.0);
    }

    /** F3 = (крихке ? 70 : 0) + min(30; вага · 3). */
    public static double factor3(boolean fragile, double weight) {
        if (weight < 0) {
            throw new IllegalArgumentException("Вага не може бути від'ємною");
        }
        double score = (fragile ? FRAGILE_SCORE : 0.0)
                + Math.min(MAX_WEIGHT_SCORE, weight * WEIGHT_SCORE_PER_KG);
        return clamp(score);
    }

    /** I = 0,40·F1 + 0,35·F2 + 0,25·F3, округлено до двох знаків. */
    public static double calculate(double f1, double f2, double f3) {
        check(f1);
        check(f2);
        check(f3);
        double result = W1 * f1 + W2 * f2 + W3 * f3;
        return Math.round(result * 100.0) / 100.0;
    }

    private static void check(double factor) {
        if (factor < 0 || factor > 100) {
            throw new IllegalArgumentException("Фактори мають бути в діапазоні 0..100");
        }
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }
}
