#!/bin/bash

# 项目状态查看脚本

echo "========================================="
echo "  训练助手App - 项目状态"
echo "========================================="
echo ""

# 1. 项目基本信息
echo "📋 项目信息"
echo "-----------------------------------"
echo "项目名称: 训练助手App (Training Assistant)"
echo "当前版本: v1.3"
echo "技术栈: Kotlin + Jetpack Compose"
echo ""

# 2. Git状态
echo "🔀 Git状态"
echo "-----------------------------------"
git branch --show-current 2>/dev/null && echo "当前分支: $(git branch --show-current)" || echo "当前分支: 未知"
git log -1 --format="最新提交: %h - %s (%cr)" 2>/dev/null || echo "最新提交: 无法获取"
echo ""

# 3. 构建状态
echo "🏗️  构建状态"
echo "-----------------------------------"
if [ -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
    echo "✅ Debug APK: 已构建"
    echo "   路径: app/build/outputs/apk/debug/app-debug.apk"
    echo "   大小: $(du -h app/build/outputs/apk/debug/app-debug.apk | cut -f1)"
else
    echo "❌ Debug APK: 未构建"
fi
echo ""

# 4. 文档状态
echo "📚 文档状态"
echo "-----------------------------------"
guide_count=$(ls -1 docs/guides/*.md 2>/dev/null | wc -l)
report_count=$(ls -1 docs/reports/*.md 2>/dev/null | wc -l)
echo "指南文档: $guide_count 个"
echo "报告文档: $report_count 个"
echo ""

# 5. 代码统计
echo "💻 代码统计"
echo "-----------------------------------"
kotlin_count=$(find app/src/main/java -name "*.kt" 2>/dev/null | wc -l)
xml_count=$(find app/src/main/res -name "*.xml" 2>/dev/null | wc -l)
echo "Kotlin文件: $kotlin_count 个"
echo "XML资源文件: $xml_count 个"
echo ""

# 6. 测试状态
echo "🧪 测试状态"
echo "-----------------------------------"
test_count=$(find app/src/test -name "*Test.kt" 2>/dev/null | wc -l)
echo "测试文件: $test_count 个"
if [ -f "app/build/reports/tests/testDebugUnitTest/index.html" ]; then
    echo "✅ 测试报告: 已生成"
    echo "   路径: app/build/reports/tests/testDebugUnitTest/index.html"
else
    echo "⚠️  测试报告: 未运行"
fi
echo ""

# 7. 依赖状态
echo "📦 依赖版本"
echo "-----------------------------------"
echo "Kotlin: 2.1.21"
echo "AGP: 8.9.0"
echo "Compose BOM: 2024.02.01"
echo "Room: 2.7.0"
echo "Vico: 2.1.3 ✅ (稳定版)"
echo ""

# 8. 快速命令
echo "🚀 快速命令"
echo "-----------------------------------"
echo "清理构建:     ./scripts/dev.sh clean"
echo "构建项目:     ./scripts/dev.sh build"
echo "运行测试:     ./scripts/dev.sh test"
echo "代码检查:     ./scripts/dev.sh lint"
echo "完整构建:     ./scripts/dev.sh full"
echo "安装到设备:   ./scripts/dev.sh install-debug"
echo ""

echo "========================================="
echo "  更多信息请查看 README.md"
echo "========================================="
