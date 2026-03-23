#!/bin/bash

# 开发辅助脚本
# 用于快速执行常见的开发任务

set -e  # 遇到错误立即退出

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 打印带颜色的消息
print_info() {
    echo -e "${BLUE}ℹ ${1}${NC}"
}

print_success() {
    echo -e "${GREEN}✓ ${1}${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠ ${1}${NC}"
}

print_error() {
    echo -e "${RED}✗ ${1}${NC}"
}

# 显示使用帮助
show_help() {
    cat << EOF
开发辅助脚本 - 快速执行常见开发任务

用法: ./dev.sh [命令]

命令:
  clean           清理构建缓存
  sync            同步Gradle依赖
  build           构建Debug版本
  release         构建Release版本
  test            运行所有测试
  test-unit       运行单元测试
  lint            运行代码检查
  detekt          运行Detekt代码质量检查
  format          格式化代码
  install-debug    安装Debug版本到设备
  full            完整构建(清理+构建+测试)
  help            显示此帮助信息

示例:
  ./dev.sh clean          # 清理构建
  ./dev.sh build          # 构建项目
  ./dev.sh test           # 运行测试
  ./dev.sh full           # 完整构建流程

EOF
}

# 清理构建缓存
clean_build() {
    print_info "清理构建缓存..."
    ./gradlew clean
    print_success "清理完成"
}

# 同步依赖
sync_deps() {
    print_info "同步Gradle依赖..."
    ./gradlew --refresh-dependencies
    print_success "依赖同步完成"
}

# 构建Debug版本
build_debug() {
    print_info "构建Debug版本..."
    ./gradlew assembleDebug
    print_success "构建完成"
    print_info "APK位置: app/build/outputs/apk/debug/app-debug.apk"
}

# 构建Release版本
build_release() {
    print_info "构建Release版本..."
    ./gradlew assembleRelease
    print_success "构建完成"
    print_info "APK位置: app/build/outputs/apk/release/app-release.apk"
}

# 运行所有测试
run_tests() {
    print_info "运行所有测试..."
    ./gradlew test
    print_success "测试完成"
    print_info "测试报告: app/build/reports/tests/testDebugUnitTest/index.html"
}

# 运行单元测试
run_unit_tests() {
    print_info "运行单元测试..."
    ./gradlew testDebugUnitTest
    print_success "单元测试完成"
}

# 运行代码检查
run_lint() {
    print_info "运行Lint检查..."
    ./gradlew lint
    print_success "Lint检查完成"
    print_info "Lint报告: app/build/reports/lint-results.html"
}

# 运行Detekt检查
run_detekt() {
    print_info "运行Detekt代码质量检查..."
    ./gradlew detekt
    print_success "Detekt检查完成"
}

# 格式化代码
format_code() {
    print_info "格式化Kotlin代码..."
    ./gradlew spotlessApply || print_warning "Spotless插件未配置，跳过格式化"
    print_success "代码格式化完成"
}

# 安装Debug版本到设备
install_debug() {
    print_info "检查设备连接..."
    adb devices
    print_info "安装Debug版本到设备..."
    ./gradlew installDebug
    print_success "安装完成"
}

# 完整构建流程
full_build() {
    print_info "开始完整构建流程..."
    clean_build
    sync_deps
    build_debug
    run_tests
    run_lint
    print_success "完整构建流程完成！"
}

# 主函数
main() {
    case "${1:-help}" in
        clean)
            clean_build
            ;;
        sync)
            sync_deps
            ;;
        build)
            build_debug
            ;;
        release)
            build_release
            ;;
        test)
            run_tests
            ;;
        test-unit)
            run_unit_tests
            ;;
        lint)
            run_lint
            ;;
        detekt)
            run_detekt
            ;;
        format)
            format_code
            ;;
        install-debug)
            install_debug
            ;;
        full)
            full_build
            ;;
        help|*)
            show_help
            ;;
    esac
}

# 执行主函数
main "$@"
