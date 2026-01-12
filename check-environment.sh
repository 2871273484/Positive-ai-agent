#!/bin/bash

# Len AI Agent 环境检查脚本
# 用于检查运行环境是否满足要求

echo "================================"
echo "Positive AI Agent 环境检查"
echo "================================"
echo ""

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 检查结果统计
PASS=0
FAIL=0
WARN=0

# 检查 Java
echo "检查 Java..."
if command -v java &> /dev/null; then
    JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}')
    JAVA_MAJOR=$(echo $JAVA_VERSION | cut -d'.' -f1)
    if [ "$JAVA_MAJOR" -ge 21 ]; then
        echo -e "${GREEN}✓${NC} Java 版本: $JAVA_VERSION (满足要求 >= 21)"
        ((PASS++))
    else
        echo -e "${RED}✗${NC} Java 版本: $JAVA_VERSION (需要 >= 21)"
        ((FAIL++))
    fi
else
    echo -e "${RED}✗${NC} 未安装 Java"
    ((FAIL++))
fi
echo ""

# 检查 Maven
echo "检查 Maven..."
if command -v mvn &> /dev/null; then
    MVN_VERSION=$(mvn -version | head -n 1 | awk '{print $3}')
    echo -e "${GREEN}✓${NC} Maven 版本: $MVN_VERSION"
    ((PASS++))
else
    echo -e "${RED}✗${NC} 未安装 Maven"
    ((FAIL++))
fi
echo ""

# 检查 Ollama
echo "检查 Ollama..."
if command -v ollama &> /dev/null; then
    OLLAMA_VERSION=$(ollama --version 2>&1 | head -n 1)
    echo -e "${GREEN}✓${NC} Ollama 已安装: $OLLAMA_VERSION"
    ((PASS++))
    
    # 检查 Ollama 服务
    echo "检查 Ollama 服务..."
    if curl -s http://localhost:11434/api/tags > /dev/null 2>&1; then
        echo -e "${GREEN}✓${NC} Ollama 服务运行中 (http://localhost:11434)"
        ((PASS++))
        
        # 检查模型
        echo "检查 qwen2.5:3b 模型..."
        if ollama list | grep -q "qwen2.5:3b"; then
            echo -e "${GREEN}✓${NC} qwen2.5:3b 模型已安装"
            ((PASS++))
        else
            echo -e "${YELLOW}⚠${NC} qwen2.5:3b 模型未安装"
            echo "  请运行: ollama pull qwen2.5:3b"
            ((WARN++))
        fi
    else
        echo -e "${YELLOW}⚠${NC} Ollama 服务未运行"
        echo "  请运行: ollama serve"
        ((WARN++))
    fi
else
    echo -e "${RED}✗${NC} 未安装 Ollama"
    echo "  请访问 https://ollama.ai/ 下载安装"
    ((FAIL++))
fi
echo ""

# 检查 MySQL (可选)
echo "检查 MySQL (可选)..."
if command -v mysql &> /dev/null; then
    MYSQL_VERSION=$(mysql --version | awk '{print $5}' | sed 's/,//')
    echo -e "${GREEN}✓${NC} MySQL 已安装: $MYSQL_VERSION"
    ((PASS++))
else
    echo -e "${YELLOW}⚠${NC} MySQL 未安装 (如不需要持久化对话记忆，可忽略)"
    ((WARN++))
fi
echo ""

# 检查端口占用
echo "检查端口占用..."
if command -v lsof &> /dev/null; then
    if lsof -Pi :8080 -sTCP:LISTEN -t >/dev/null 2>&1; then
        echo -e "${YELLOW}⚠${NC} 端口 8080 已被占用"
        echo "  请修改 application-local.yml 中的端口配置"
        ((WARN++))
    else
        echo -e "${GREEN}✓${NC} 端口 8080 可用"
        ((PASS++))
    fi
elif command -v netstat &> /dev/null; then
    if netstat -an | grep -q ":8080.*LISTEN"; then
        echo -e "${YELLOW}⚠${NC} 端口 8080 已被占用"
        echo "  请修改 application-local.yml 中的端口配置"
        ((WARN++))
    else
        echo -e "${GREEN}✓${NC} 端口 8080 可用"
        ((PASS++))
    fi
else
    echo -e "${YELLOW}⚠${NC} 无法检查端口占用 (lsof/netstat 未安装)"
    ((WARN++))
fi
echo ""

# 检查内存
echo "检查系统内存..."
if command -v free &> /dev/null; then
    TOTAL_MEM=$(free -g | awk '/^Mem:/{print $2}')
    if [ "$TOTAL_MEM" -ge 4 ]; then
        echo -e "${GREEN}✓${NC} 系统内存: ${TOTAL_MEM}GB (满足要求 >= 4GB)"
        ((PASS++))
    else
        echo -e "${YELLOW}⚠${NC} 系统内存: ${TOTAL_MEM}GB (建议 >= 4GB)"
        echo "  考虑使用更小的模型: qwen2.5:1.5b"
        ((WARN++))
    fi
elif command -v sysctl &> /dev/null; then
    TOTAL_MEM=$(sysctl -n hw.memsize 2>/dev/null | awk '{print int($1/1024/1024/1024)}')
    if [ "$TOTAL_MEM" -ge 4 ]; then
        echo -e "${GREEN}✓${NC} 系统内存: ${TOTAL_MEM}GB (满足要求 >= 4GB)"
        ((PASS++))
    else
        echo -e "${YELLOW}⚠${NC} 系统内存: ${TOTAL_MEM}GB (建议 >= 4GB)"
        echo "  考虑使用更小的模型: qwen2.5:1.5b"
        ((WARN++))
    fi
else
    echo -e "${YELLOW}⚠${NC} 无法检查系统内存"
    ((WARN++))
fi
echo ""

# 检查 GPU (可选)
echo "检查 GPU (可选)..."
if command -v nvidia-smi &> /dev/null; then
    GPU_INFO=$(nvidia-smi --query-gpu=name --format=csv,noheader | head -n 1)
    echo -e "${GREEN}✓${NC} 检测到 NVIDIA GPU: $GPU_INFO"
    echo "  Ollama 将使用 GPU 加速"
    ((PASS++))
elif command -v rocm-smi &> /dev/null; then
    echo -e "${GREEN}✓${NC} 检测到 AMD GPU (ROCm)"
    echo "  Ollama 将使用 GPU 加速"
    ((PASS++))
elif [ "$(uname)" == "Darwin" ] && [ "$(uname -m)" == "arm64" ]; then
    echo -e "${GREEN}✓${NC} 检测到 Apple Silicon"
    echo "  Ollama 将使用 Metal 加速"
    ((PASS++))
else
    echo -e "${YELLOW}⚠${NC} 未检测到 GPU (将使用 CPU 运行)"
    echo "  性能可能较慢，建议使用 GPU"
    ((WARN++))
fi
echo ""

# 总结
echo "================================"
echo "检查结果总结"
echo "================================"
echo -e "${GREEN}通过: $PASS${NC}"
echo -e "${YELLOW}警告: $WARN${NC}"
echo -e "${RED}失败: $FAIL${NC}"
echo ""

if [ $FAIL -eq 0 ]; then
    echo -e "${GREEN}✓ 环境检查通过！可以启动应用。${NC}"
    echo ""
    echo "启动命令:"
    echo "  mvn spring-boot:run -Dspring-boot.run.profiles=local"
    echo ""
    exit 0
else
    echo -e "${RED}✗ 环境检查失败！请先解决上述问题。${NC}"
    echo ""
    echo "常见解决方案:"
    echo "  1. 安装 Java 21: https://adoptium.net/"
    echo "  2. 安装 Maven: https://maven.apache.org/download.cgi"
    echo "  3. 安装 Ollama: https://ollama.ai/"
    echo "  4. 拉取模型: ollama pull qwen2.5:3b"
    echo ""
    exit 1
fi
