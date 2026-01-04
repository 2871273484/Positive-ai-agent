package com.xr.positiveaiagent.agent;

import com.xr.positiveaiagent.agent.model.AgentState;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * ReAct (Reasoning and Acting) 模式的代理抽象类
 * 实现了思考-行动的循环模式
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class ReActAgent extends BaseAgent {

    /**
     * 处理当前状态并决定下一步行动  
     *
     * @return 是否需要执行行动，true表示需要执行，false表示不需要执行  
     */
    public abstract boolean think();

    /**
     * 执行决定的行动  
     *
     * @return 行动执行结果
     */
    public abstract String act();

    /**
     * 执行单个步骤：思考和行动  
     *
     * @return 步骤执行结果
     */
    @Override
    public String step() {
        StringBuilder result = new StringBuilder();
        try {
            // 思考阶段
            boolean shouldAct = think();
            
            if (!shouldAct) {
                setState(AgentState.FINISHED);
                return result.toString();
            }
            
            // 获取工具名称（如果是 ToolCallAgent）
            String toolDisplay = "";
            if (this instanceof ToolCallAgent) {
                toolDisplay = ((ToolCallAgent) this).getPendingToolNamesDisplay();
            }
            
            // 显示正在调用的工具
            if (!toolDisplay.isEmpty()) {
                result.append("调用 ").append(toolDisplay).append(" ");
            }
            
            // 行动阶段
            String actResult = act();
            if (actResult != null && !actResult.trim().isEmpty()) {
                result.append(actResult);
            }
            
            return result.toString();
        } catch (Exception e) {
            // 处理异常
            e.printStackTrace();
            return "执行失败: " + e.getMessage();
        }
    }
}
