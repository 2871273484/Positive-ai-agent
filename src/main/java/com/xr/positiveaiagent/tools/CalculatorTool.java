package com.xr.positiveaiagent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 计算器工具类
 * 支持基本算术运算、科学计算、三角函数等
 */
public class CalculatorTool {

    private static final Logger log = LoggerFactory.getLogger(CalculatorTool.class);
    
    // 使用实例变量而不是静态变量，避免初始化问题
    private ScriptEngine engine;
    
    public CalculatorTool() {
        try {
            ScriptEngineManager manager = new ScriptEngineManager();
            this.engine = manager.getEngineByName("nashorn");
            
            // 如果 nashorn 不可用，尝试其他引擎
            if (this.engine == null) {
                this.engine = manager.getEngineByName("JavaScript");
            }
            if (this.engine == null) {
                this.engine = manager.getEngineByName("js");
            }
            if (this.engine == null) {
                this.engine = manager.getEngineByName("graal.js");
            }
            if (this.engine == null) {
                this.engine = manager.getEngineByName("rhino");
            }
            
            if (this.engine == null) {
                log.warn("无法初始化 JavaScript 引擎，将使用备用计算方法");
                log.info("可用引擎: {}", 
                    manager.getEngineFactories().stream()
                        .map(f -> f.getEngineName() + " (" + f.getNames() + ")")
                        .toList());
            } else {
                log.info("成功初始化计算引擎: {}", engine.getFactory().getEngineName());
            }
        } catch (Exception e) {
            log.error("初始化计算引擎时出错", e);
            this.engine = null;
        }
    }

    /**
     * 执行数学计算
     * 支持：加减乘除、幂运算、三角函数、对数、开方等
     * 
     * @param expression 数学表达式，例如：
     *                   - 基本运算: "2 + 3 * 4"
     *                   - 幂运算: "2 ** 10" 或 "Math.pow(2, 10)"
     *                   - 三角函数: "Math.sin(Math.PI / 2)"
     *                   - 对数: "Math.log(100)"
     *                   - 开方: "Math.sqrt(16)"
     * @return 计算过程和结果
     */
    @Tool(description = "【仅限纯数字计算】此工具只能计算纯数字表达式！如果输入包含任何中文、'搜'、'查'、'找'等词，绝对禁止使用此工具！适用：'123*456'、'2+3'、'Math.sqrt(16)'。禁止：任何包含文字的输入。")
    public String calculate(@ToolParam(description = "纯数学表达式，只能包含数字和数学符号，例如：'2 + 3 * 4'、'Math.sqrt(16)'、'Math.pow(2, 10)'。如果包含任何中文或文字内容，不要使用此工具！") String expression) {
        try {
            log.info("收到计算请求，表达式: '{}'", expression);
            
            // 检查表达式是否为空
            if (expression == null || expression.trim().isEmpty()) {
                log.error("计算表达式为空或null");
                return "错误：请提供要计算的数学表达式。例如：'2 + 3'、'10 * 5'、'Math.sqrt(16)' 等";
            }
            
            // 检查引擎是否可用
            if (engine == null) {
                log.error("JavaScript 引擎未初始化，尝试使用备用计算方法");
                return calculateFallback(expression);
            }
            
            log.info("计算表达式: {}", expression);
            
            // 保存原始表达式
            String originalExpression = expression;
            
            // 预处理表达式
            String processedExpression = preprocessExpression(expression);
            log.debug("预处理后的表达式: {}", processedExpression);
            
            // 执行计算
            Object result = engine.eval(processedExpression);
            
            if (result == null) {
                return "❌ 计算错误：表达式无效";
            }
            
            // 格式化结果
            String formattedResult = formatResult(result);
            log.info("计算结果: {} = {}", expression, formattedResult);
            
            // 直接返回结果
            return formattedResult;
            
        } catch (Exception e) {
            log.error("计算表达式时出错: {}", expression, e);
            return "计算错误: " + e.getMessage();
        }
    }
    
    /**
     * 备用计算方法（当 ScriptEngine 不可用时）
     */
    private String calculateFallback(String expression) {
        try {
            // 检查表达式是否为空
            if (expression == null || expression.trim().isEmpty()) {
                return "错误：计算表达式不能为空";
            }
            
            log.info("使用备用计算方法处理: {}", expression);
            
            // 预处理表达式
            String processed = preprocessExpression(expression);
            log.info("预处理后: {}", processed);
            
            // 处理幂运算 (例如: 2**2, 2^2)
            if (processed.matches("\\d+\\*\\*\\d+") || processed.matches("\\d+\\^\\d+")) {
                String[] parts = processed.split("[\\*\\^]+");
                if (parts.length == 2) {
                    double base = Double.parseDouble(parts[0]);
                    double exponent = Double.parseDouble(parts[1]);
                    double result = Math.pow(base, exponent);
                    return formatResult(result);
                }
            }
            
            // 处理简单的两数运算
            if (processed.matches(".*[+\\-*/].*")) {
                // 尝试匹配 数字 运算符 数字 的模式
                if (processed.matches("\\d+\\.?\\d*\\s*[+\\-*/]\\s*\\d+\\.?\\d*")) {
                    String[] parts = processed.split("\\s*([+\\-*/])\\s*");
                    if (parts.length == 2) {
                        double a = Double.parseDouble(parts[0]);
                        double b = Double.parseDouble(parts[1]);
                        
                        // 提取运算符
                        String op = processed.replaceAll("[^+\\-*/]", "");
                        if (op.length() == 1) {
                            return quickCalc(a, op, b);
                        }
                    }
                }
            }
            
            // 处理单个数字
            if (processed.matches("\\d+\\.?\\d*")) {
                return processed;
            }
            
            return "无法计算表达式: " + expression + "（计算引擎不可用，且表达式过于复杂）";
        } catch (Exception e) {
            log.error("备用计算方法失败", e);
            return "计算错误: " + e.getMessage();
        }
    }
    
    /**
     * 预处理表达式
     * 将常见的数学符号和中文表达转换为 JavaScript 可识别的格式
     */
    private String preprocessExpression(String expression) {
        // 移除空格
        expression = expression.trim();
        
        // 处理中文数学表达
        expression = expression.replace("的平方", "**2");
        expression = expression.replace("的立方", "**3");
        expression = expression.replace("的", "");  // 移除"的"字
        expression = expression.replace("次方", "**");
        expression = expression.replace("乘以", "*");
        expression = expression.replace("除以", "/");
        expression = expression.replace("加", "+");
        expression = expression.replace("减", "-");
        
        // 替换常见的数学符号
        expression = expression.replace("×", "*");
        expression = expression.replace("÷", "/");
        expression = expression.replace("π", "Math.PI");
        expression = expression.replace("pi", "Math.PI");
        
        // 处理 e（自然对数的底）- 但要避免替换单词中的 e
        expression = expression.replaceAll("\\be\\b", "Math.E");
        
        // 处理百分号
        expression = expression.replaceAll("(\\d+)%", "($1/100)");
        
        // 处理平方、立方等上标符号
        expression = expression.replace("²", "**2");
        expression = expression.replace("³", "**3");
        expression = expression.replace("⁴", "**4");
        expression = expression.replace("⁵", "**5");
        
        // 处理中文函数名
        expression = expression.replace("平方根", "Math.sqrt");
        expression = expression.replace("开方", "Math.sqrt");
        expression = expression.replace("根号", "Math.sqrt");
        expression = expression.replace("正弦", "Math.sin");
        expression = expression.replace("余弦", "Math.cos");
        expression = expression.replace("正切", "Math.tan");
        expression = expression.replace("对数", "Math.log");
        expression = expression.replace("绝对值", "Math.abs");
        
        return expression;
    }
    
    /**
     * 格式化计算结果
     */
    private String formatResult(Object result) {
        if (result instanceof Number) {
            double value = ((Number) result).doubleValue();
            
            // 检查是否为整数
            if (value == Math.floor(value) && !Double.isInfinite(value)) {
                return String.valueOf((long) value);
            }
            
            // 检查是否为无穷大或 NaN
            if (Double.isInfinite(value)) {
                return value > 0 ? "∞" : "-∞";
            }
            if (Double.isNaN(value)) {
                return "未定义";
            }
            
            // 使用 BigDecimal 进行精确格式化
            try {
                BigDecimal bd = BigDecimal.valueOf(value);
                bd = bd.setScale(10, RoundingMode.HALF_UP);
                bd = bd.stripTrailingZeros();
                return bd.toPlainString();
            } catch (Exception e) {
                return String.valueOf(value);
            }
        }
        
        return result.toString();
    }
    
    /**
     * 快速计算（简化版，只支持基本运算）
     */
    @Tool(description = "快速计算两个数的基本运算")
    public String quickCalc(
            @ToolParam(description = "第一个数字") double a,
            @ToolParam(description = "运算符：+、-、*、/") String operator,
            @ToolParam(description = "第二个数字") double b) {
        try {
            double result;
            String operatorSymbol = operator;
            
            switch (operator) {
                case "+":
                    result = a + b;
                    break;
                case "-":
                    result = a - b;
                    break;
                case "*":
                case "×":
                    result = a * b;
                    operatorSymbol = "×";
                    break;
                case "/":
                case "÷":
                    if (b == 0) {
                        return "错误：除数不能为零";
                    }
                    result = a / b;
                    operatorSymbol = "÷";
                    break;
                default:
                    return "错误：不支持的运算符 " + operator;
            }
            
            // 直接返回结果
            return formatResult(result);
        } catch (Exception e) {
            log.error("快速计算出错", e);
            return "计算错误: " + e.getMessage();
        }
    }
}
