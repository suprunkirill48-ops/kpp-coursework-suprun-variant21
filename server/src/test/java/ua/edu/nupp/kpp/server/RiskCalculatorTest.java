package ua.edu.nupp.kpp.server;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестування інтегрального показника доставки")
class RiskCalculatorTest {

    private static final double EPS = 0.000001;

    // ===== ІНТЕГРАЛЬНИЙ ПОКАЗНИК =====

    @Test
    @DisplayName("1. Нульові фактори дають нульовий показник")
    void calculateZero() {
        assertEquals(
                0.0,
                RiskCalculator.calculate(0, 0, 0),
                EPS
        );
    }

    @Test
    @DisplayName("2. Максимальні фактори дають 100")
    void calculateMaximum() {
        assertEquals(
                100.0,
                RiskCalculator.calculate(100, 100, 100),
                EPS
        );
    }

    @Test
    @DisplayName("3. Перевірка вагових коефіцієнтів")
    void calculateWeighted() {
        // 0.40 * 50 + 0.35 * 80 + 0.25 * 40 = 58
        assertEquals(
                58.0,
                RiskCalculator.calculate(50, 80, 40),
                EPS
        );
    }

    @Test
    @DisplayName("4. Округлення результату до двох знаків")
    void calculateRounding() {
        // 0.40*33.333 + 0.35*44.444 + 0.25*55.555
        assertEquals(
                42.78,
                RiskCalculator.calculate(
                        33.333,
                        44.444,
                        55.555
                ),
                EPS
        );
    }

    // ===== ФАКТОР F1 =====

    @Test
    @DisplayName("5. F1 для вартості 5000 грн")
    void factor1Normal() {
        assertEquals(
                50.0,
                RiskCalculator.factor1(5000.0),
                EPS
        );
    }

    @Test
    @DisplayName("6. F1 обмежується значенням 100")
    void factor1Maximum() {
        assertEquals(
                100.0,
                RiskCalculator.factor1(20000.0),
                EPS
        );
    }

    @Test
    @DisplayName("7. F1 без заявленої вартості дорівнює 0")
    void factor1Null() {
        assertEquals(
                0.0,
                RiskCalculator.factor1(null),
                EPS
        );
    }

    // ===== ФАКТОР F2 =====

    @Test
    @DisplayName("8. F2 для затримки 60 хвилин")
    void factor2Normal() {
        assertEquals(
                50.0,
                RiskCalculator.factor2(60),
                EPS
        );
    }

    @Test
    @DisplayName("9. F2 обмежується значенням 100")
    void factor2Maximum() {
        assertEquals(
                100.0,
                RiskCalculator.factor2(300),
                EPS
        );
    }

    // ===== ФАКТОР F3 =====

    @Test
    @DisplayName("10. F3 для крихкого вантажу вагою 5 кг")
    void factor3Fragile() {
        // 70 + 5 * 3 = 85
        assertEquals(
                85.0,
                RiskCalculator.factor3(true, 5),
                EPS
        );
    }

    @Test
    @DisplayName("11. F3 для некрихкого вантажу вагою 5 кг")
    void factor3NotFragile() {
        assertEquals(
                15.0,
                RiskCalculator.factor3(false, 5),
                EPS
        );
    }

    @Test
    @DisplayName("12. F3 не перевищує 100")
    void factor3Maximum() {
        assertEquals(
                100.0,
                RiskCalculator.factor3(true, 100),
                EPS
        );
    }

    // ===== ЧАС ДОСТАВКИ =====

    @Test
    @DisplayName("13. Доставка в межах SLA не має затримки")
    void delayWithinSla() {
        LocalDateTime start =
                LocalDateTime.of(2026, 11, 20, 10, 0);

        LocalDateTime end =
                start.plusMinutes(45);

        assertEquals(
                0,
                RiskCalculator.delayMinutes(start, end, end)
        );
    }

    @Test
    @DisplayName("14. Затримка обчислюється понад 60 хвилин")
    void delayAfterSla() {
        LocalDateTime start =
                LocalDateTime.of(2026, 11, 20, 10, 0);

        LocalDateTime end =
                start.plusMinutes(90);

        assertEquals(
                30,
                RiskCalculator.delayMinutes(start, end, end)
        );
    }

    // ===== НЕДОПУСТИМІ ЗНАЧЕННЯ =====

    @Test
    @DisplayName("15. Від'ємна вартість заборонена")
    void negativeDeclaredValue() {
        assertThrows(
                IllegalArgumentException.class,
                () -> RiskCalculator.factor1(-100.0)
        );
    }

    @Test
    @DisplayName("16. Від'ємна затримка заборонена")
    void negativeDelay() {
        assertThrows(
                IllegalArgumentException.class,
                () -> RiskCalculator.factor2(-10)
        );
    }

    @Test
    @DisplayName("17. Від'ємна вага заборонена")
    void negativeWeight() {
        assertThrows(
                IllegalArgumentException.class,
                () -> RiskCalculator.factor3(true, -5)
        );
    }

    @Test
    @DisplayName("18. Фактор понад 100 заборонений")
    void invalidFactor() {
        assertThrows(
                IllegalArgumentException.class,
                () -> RiskCalculator.calculate(120, 50, 50)
        );
    }
}
