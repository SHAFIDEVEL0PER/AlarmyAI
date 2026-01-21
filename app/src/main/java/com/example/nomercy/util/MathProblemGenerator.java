package com.example.nomercy.util;

import java.util.Random;
import android.util.Pair;

/**
 * Генератор математических задач для отключения будильника
 */
public class MathProblemGenerator {
    
    public enum ProblemType {
        MATH_EXPRESSION,
        EQUATION
    }
    
    public enum MathDifficulty {
        VERY_EASY("Очень просто"),      // Простое сложение/вычитание
        HARD("Сложно"),                  // Умножение, деление
        VERY_HARD("Очень тяжело"),       // Со скобками
        HELL_MODE("Адский режим");       // Всё вместе, включая дроби
        
        private final String displayName;
        
        MathDifficulty(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
    }
    
    public enum EquationDifficulty {
        SIMPLE("Простые уравнения"),           // ax + b = c
        MODERATE("Средние уравнения"),         // ax + by = c, dx + ey = f
        COMPLEX("Сложные уравнения"),          // С квадратами: ax² + bx = c
        EXTREME("Экстремальные уравнения");    // Сложные системы и кубы
        
        private final String displayName;
        
        EquationDifficulty(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
    }
    
    private static final Random random = new Random();
    
    /**
     * Генерирует математическое выражение в зависимости от сложности
     * @return Pair<String, Integer> - выражение и правильный ответ
     */
    public static Pair<String, Integer> generateMathExpression(MathDifficulty difficulty) {
        switch (difficulty) {
            case VERY_EASY:
                return generateVeryEasyExpression();
            case HARD:
                return generateHardExpression();
            case VERY_HARD:
                return generateVeryHardExpression();
            case HELL_MODE:
                return generateHellModeExpression();
            default:
                return generateVeryEasyExpression();
        }
    }
    
    /**
     * Генерирует уравнение с неизвестными
     * @return Pair<String, Pair<Integer, Integer>> - уравнение и правильные ответы (x, y)
     */
    public static Pair<String, Pair<Integer, Integer>> generateEquation(EquationDifficulty difficulty) {
        switch (difficulty) {
            case SIMPLE:
                return generateSimpleEquation();
            case MODERATE:
                return generateModerateEquation();
            case COMPLEX:
                return generateComplexEquation();
            case EXTREME:
                return generateExtremeEquation();
            default:
                return generateSimpleEquation();
        }
    }
    
    // Очень простое выражение: a + b или a - b
    private static Pair<String, Integer> generateVeryEasyExpression() {
        int a = random.nextInt(50) + 1;
        int b = random.nextInt(50) + 1;
        boolean isAddition = random.nextBoolean();
        
        if (isAddition) {
            return new Pair<>(a + " + " + b, a + b);
        } else {
            // Убеждаемся, что результат положительный
            if (a < b) {
                int temp = a;
                a = b;
                b = temp;
            }
            return new Pair<>(a + " - " + b, a - b);
        }
    }
    
    // Сложное выражение: включает умножение и деление
    private static Pair<String, Integer> generateHardExpression() {
        int a = random.nextInt(20) + 1;
        int b = random.nextInt(10) + 1;
        int c = random.nextInt(20) + 1;
        int operation = random.nextInt(4);
        
        switch (operation) {
            case 0: // a * b + c
                return new Pair<>(a + " × " + b + " + " + c, a * b + c);
            case 1: // a * b - c
                int result1 = a * b - c;
                if (result1 < 0) {
                    return new Pair<>(a + " × " + b + " + " + c, a * b + c);
                }
                return new Pair<>(a + " × " + b + " - " + c, result1);
            case 2: // a + b * c
                return new Pair<>(a + " + " + b + " × " + c, a + b * c);
            case 3: // деление (убеждаемся, что делится нацело)
                int divisor = random.nextInt(5) + 2;
                int dividend = divisor * (random.nextInt(10) + 1);
                int add = random.nextInt(20) + 1;
                return new Pair<>(dividend + " ÷ " + divisor + " + " + add, dividend / divisor + add);
            default:
                return new Pair<>(a + " × " + b, a * b);
        }
    }
    
    // Очень сложное выражение: со скобками
    private static Pair<String, Integer> generateVeryHardExpression() {
        int a = random.nextInt(15) + 1;
        int b = random.nextInt(15) + 1;
        int c = random.nextInt(10) + 1;
        int d = random.nextInt(10) + 1;
        int operation = random.nextInt(4);
        
        switch (operation) {
            case 0: // (a + b) * c
                return new Pair<>("(" + a + " + " + b + ") × " + c, (a + b) * c);
            case 1: // a * (b + c)
                return new Pair<>(a + " × (" + b + " + " + c + ")", a * (b + c));
            case 2: // (a - b) * c + d
                if (a < b) {
                    int temp = a;
                    a = b;
                    b = temp;
                }
                return new Pair<>("(" + a + " - " + b + ") × " + c + " + " + d, (a - b) * c + d);
            case 3: // a + (b * c) - d
                int result = a + (b * c) - d;
                if (result < 0) {
                    return new Pair<>(a + " + (" + b + " × " + c + ") + " + d, a + (b * c) + d);
                }
                return new Pair<>(a + " + (" + b + " × " + c + ") - " + d, result);
            default:
                return new Pair<>("(" + a + " + " + b + ") × " + c, (a + b) * c);
        }
    }
    
    // Адский режим: всё вместе, сложные выражения
    private static Pair<String, Integer> generateHellModeExpression() {
        int a = random.nextInt(20) + 5;
        int b = random.nextInt(15) + 3;
        int c = random.nextInt(10) + 2;
        int d = random.nextInt(8) + 2;
        int e = random.nextInt(5) + 1;
        int operation = random.nextInt(6);
        
        switch (operation) {
            case 0: // ((a + b) * c - d) / e (убеждаемся, что делится нацело)
                int temp = (a + b) * c - d;
                while (temp % e != 0 || temp <= 0) {
                    e = random.nextInt(5) + 1;
                    d = random.nextInt(8) + 2;
                    temp = (a + b) * c - d;
                }
                return new Pair<>("((" + a + " + " + b + ") × " + c + " - " + d + ") ÷ " + e, temp / e);
                
            case 1: // a * b + c * d - e
                int result = a * b + c * d - e;
                if (result < 0) {
                    return new Pair<>(a + " × " + b + " + " + c + " × " + d + " + " + e, a * b + c * d + e);
                }
                return new Pair<>(a + " × " + b + " + " + c + " × " + d + " - " + e, result);
                
            case 2: // (a * b - c) * (d + e)
                int part1 = a * b - c;
                if (part1 <= 0) {
                    part1 = a * b + c;
                    return new Pair<>("(" + a + " × " + b + " + " + c + ") × (" + d + " + " + e + ")", 
                                    part1 * (d + e));
                }
                return new Pair<>("(" + a + " × " + b + " - " + c + ") × (" + d + " + " + e + ")", 
                                part1 * (d + e));
                
            case 3: // a² + b * c
                return new Pair<>(a + "² + " + b + " × " + c, a * a + b * c);
                
            case 4: // (a + b)² - c * d
                int square = (a + b) * (a + b);
                int subtract = c * d;
                if (square - subtract < 0) {
                    return new Pair<>("(" + a + " + " + b + ")² + " + c + " × " + d, square + subtract);
                }
                return new Pair<>("(" + a + " + " + b + ")² - " + c + " × " + d, square - subtract);
                
            case 5: // Дробное выражение, но результат целый
                int numerator = random.nextInt(10) + 1;
                int denominator = random.nextInt(5) + 1;
                int multiplier = random.nextInt(8) + 2;
                int wholeNumber = numerator * multiplier;
                return new Pair<>("(" + wholeNumber + " ÷ " + numerator + ") × " + denominator, 
                                (wholeNumber / numerator) * denominator);
                
            default:
                return generateVeryHardExpression();
        }
    }
    
    // Простое уравнение: ax + b = c, решить для x
    private static Pair<String, Pair<Integer, Integer>> generateSimpleEquation() {
        int x = random.nextInt(20) + 1;
        int a = random.nextInt(10) + 1;
        int b = random.nextInt(30) + 1;
        int c = a * x + b;
        
        String equation = a + "x + " + b + " = " + c;
        return new Pair<>(equation, new Pair<>(x, 0)); // y = 0 для простого уравнения
    }
    
    // Среднее уравнение: система из двух уравнений
    private static Pair<String, Pair<Integer, Integer>> generateModerateEquation() {
        int x = random.nextInt(10) + 1;
        int y = random.nextInt(10) + 1;
        
        int a1 = random.nextInt(5) + 1;
        int b1 = random.nextInt(5) + 1;
        int c1 = a1 * x + b1 * y;
        
        int a2 = random.nextInt(5) + 1;
        int b2 = random.nextInt(5) + 1;
        int c2 = a2 * x + b2 * y;
        
        String equation = a1 + "x + " + b1 + "y = " + c1 + "\n" +
                         a2 + "x + " + b2 + "y = " + c2;
        
        return new Pair<>(equation, new Pair<>(x, y));
    }
    
    // Сложное уравнение: с квадратами
    private static Pair<String, Pair<Integer, Integer>> generateComplexEquation() {
        int x = random.nextInt(8) + 1;
        int y = random.nextInt(8) + 1;
        
        int type = random.nextInt(3);
        
        switch (type) {
            case 0: // x² + ay = b
                int a = random.nextInt(5) + 1;
                int b = x * x + a * y;
                return new Pair<>("x² + " + a + "y = " + b, new Pair<>(x, y));
                
            case 1: // ax² + by² = c
                int a1 = random.nextInt(3) + 1;
                int b1 = random.nextInt(3) + 1;
                int c1 = a1 * x * x + b1 * y * y;
                return new Pair<>(a1 + "x² + " + b1 + "y² = " + c1, new Pair<>(x, y));
                
            case 2: // x² + xy = c
                int c2 = x * x + x * y;
                return new Pair<>("x² + xy = " + c2 + " (при y = " + y + ")", new Pair<>(x, y));

            default:
                return generateModerateEquation();
        }
    }

    // Экстремальное уравнение: сложные системы, кубы
    private static Pair<String, Pair<Integer, Integer>> generateExtremeEquation() {
        int x = random.nextInt(6) + 1;
        int y = random.nextInt(6) + 1;

        int type = random.nextInt(4);

        switch (type) {
            case 0: // x³ + ay = b
                int a = random.nextInt(5) + 1;
                int b = x * x * x + a * y;
                return new Pair<>("x³ + " + a + "y = " + b + " (при y = " + y + ")", new Pair<>(x, y));

            case 1: // ax² + bx + c = d, решить для x
                int a1 = random.nextInt(3) + 1;
                int b1 = random.nextInt(10) + 1;
                int c1 = random.nextInt(20) + 1;
                int d1 = a1 * x * x + b1 * x + c1;
                return new Pair<>(a1 + "x² + " + b1 + "x + " + c1 + " = " + d1, new Pair<>(x, 0));

            case 2: // (x + a)² + (y + b)² = c
                int a2 = random.nextInt(5) + 1;
                int b2 = random.nextInt(5) + 1;
                int c2 = (x + a2) * (x + a2) + (y + b2) * (y + b2);
                return new Pair<>("(x + " + a2 + ")² + (y + " + b2 + ")² = " + c2 + " (при y = " + y + ")", new Pair<>(x, y));

            case 3: // Система: x + y = s, x * y = p
                int s = x + y;
                int p = x * y;
                return new Pair<>("x + y = " + s + "\nx × y = " + p, new Pair<>(x, y));

            default:
                return generateComplexEquation();
        }
    }
}
