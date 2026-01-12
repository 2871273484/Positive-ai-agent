package com.xr.positiveaiagent.tools;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 计算器工具测试
 */
@SpringBootTest
class CalculatorToolTest {

    private final CalculatorTool calculator = new CalculatorTool();

    @Test
    void testBasicArithmetic() {
        // 加法
        String result1 = calculator.calculate("2 + 3");
        System.out.println("2 + 3 = " + result1);
        Assertions.assertEquals("5", result1);

        // 减法
        String result2 = calculator.calculate("10 - 4");
        System.out.println("10 - 4 = " + result2);
        Assertions.assertEquals("6", result2);

        // 乘法
        String result3 = calculator.calculate("6 * 7");
        System.out.println("6 * 7 = " + result3);
        Assertions.assertEquals("42", result3);

        // 除法
        String result4 = calculator.calculate("20 / 4");
        System.out.println("20 / 4 = " + result4);
        Assertions.assertEquals("5", result4);
    }

    @Test
    void testComplexExpression() {
        // 复杂表达式
        String result = calculator.calculate("2 + 3 * 4 - 5");
        System.out.println("2 + 3 * 4 - 5 = " + result);
        Assertions.assertEquals("9", result);

        // 带括号
        String result2 = calculator.calculate("(2 + 3) * 4");
        System.out.println("(2 + 3) * 4 = " + result2);
        Assertions.assertEquals("20", result2);
    }

    @Test
    void testPowerOperation() {
        // 幂运算
        String result1 = calculator.calculate("2 ** 10");
        System.out.println("2 ** 10 = " + result1);
        Assertions.assertEquals("1024", result1);

        // Math.pow
        String result2 = calculator.calculate("Math.pow(3, 3)");
        System.out.println("Math.pow(3, 3) = " + result2);
        Assertions.assertEquals("27", result2);
    }

    @Test
    void testMathFunctions() {
        // 平方根
        String result1 = calculator.calculate("Math.sqrt(16)");
        System.out.println("Math.sqrt(16) = " + result1);
        Assertions.assertEquals("4", result1);

        // 绝对值
        String result2 = calculator.calculate("Math.abs(-10)");
        System.out.println("Math.abs(-10) = " + result2);
        Assertions.assertEquals("10", result2);

        // 最大值
        String result3 = calculator.calculate("Math.max(5, 10)");
        System.out.println("Math.max(5, 10) = " + result3);
        Assertions.assertEquals("10", result3);

        // 最小值
        String result4 = calculator.calculate("Math.min(5, 10)");
        System.out.println("Math.min(5, 10) = " + result4);
        Assertions.assertEquals("5", result4);
    }

    @Test
    void testTrigonometric() {
        // 正弦
        String result1 = calculator.calculate("Math.sin(Math.PI / 2)");
        System.out.println("Math.sin(Math.PI / 2) = " + result1);
        Assertions.assertEquals("1", result1);

        // 余弦
        String result2 = calculator.calculate("Math.cos(0)");
        System.out.println("Math.cos(0) = " + result2);
        Assertions.assertEquals("1", result2);
    }

    @Test
    void testLogarithm() {
        // 自然对数
        String result1 = calculator.calculate("Math.log(Math.E)");
        System.out.println("Math.log(Math.E) = " + result1);
        Assertions.assertEquals("1", result1);

        // 以10为底的对数
        String result2 = calculator.calculate("Math.log10(100)");
        System.out.println("Math.log10(100) = " + result2);
        Assertions.assertEquals("2", result2);
    }

    @Test
    void testQuickCalc() {
        // 快速加法
        String result1 = calculator.quickCalc(10, "+", 5);
        System.out.println("10 + 5 = " + result1);
        Assertions.assertEquals("15", result1);

        // 快速乘法
        String result2 = calculator.quickCalc(6, "*", 7);
        System.out.println("6 * 7 = " + result2);
        Assertions.assertEquals("42", result2);

        // 快速除法
        String result3 = calculator.quickCalc(20, "/", 4);
        System.out.println("20 / 4 = " + result3);
        Assertions.assertEquals("5", result3);
    }

    @Test
    void testChineseSymbols() {
        // 中文符号
        String result1 = calculator.calculate("10 × 5");
        System.out.println("10 × 5 = " + result1);
        Assertions.assertEquals("50", result1);

        String result2 = calculator.calculate("20 ÷ 4");
        System.out.println("20 ÷ 4 = " + result2);
        Assertions.assertEquals("5", result2);
    }

    @Test
    void testPercentage() {
        // 百分比
        String result = calculator.calculate("50%");
        System.out.println("50% = " + result);
        Assertions.assertEquals("0.5", result);
    }

    @Test
    void testDecimalPrecision() {
        // 小数精度
        String result = calculator.calculate("0.1 + 0.2");
        System.out.println("0.1 + 0.2 = " + result);
        // JavaScript 的浮点数精度问题
        Assertions.assertNotNull(result);
    }

    @Test
    void testDivisionByZero() {
        // 除以零
        String result = calculator.quickCalc(10, "/", 0);
        System.out.println("10 / 0 = " + result);
        Assertions.assertTrue(result.contains("错误") || result.contains("零"));
    }

    @Test
    void testInvalidExpression() {
        // 无效表达式
        String result = calculator.calculate("2 + + 3");
        System.out.println("2 + + 3 = " + result);
        Assertions.assertTrue(result.contains("错误"));
    }
}
