@echo off
REM 开发辅助脚本 - Windows版本
REM 用于快速执行常见的开发任务

setlocal enabledelayedexpansion

REM 颜色设置（Windows 10+）
set "INFO=[92m"
set "SUCCESS=[92m"
set "WARNING=[93m"
set "ERROR=[91m"
set "NC=[0m"

REM 显示帮助信息
if "%1"=="" goto help
if "%1"=="help" goto help
if "%1"=="clean" goto clean
if "%1"=="sync" goto sync
if "%1"=="build" goto build
if "%1"=="release" goto release
if "%1"=="test" goto test
if "%1"=="test-unit" goto test_unit
if "%1"=="lint" goto lint
if "%1"=="detekt" goto detekt
if "%1"=="format" goto format
if "%1"=="install-debug" goto install_debug
if "%1"=="full" goto full
goto help

:help
echo 开发辅助脚本 - 快速执行常见开发任务
echo.
echo 用法: dev.bat [命令]
echo.
echo 命令:
echo   clean           清理构建缓存
echo   sync            同步Gradle依赖
echo   build           构建Debug版本
echo   release         构建Release版本
echo   test            运行所有测试
echo   test-unit       运行单元测试
echo   lint            运行代码检查
echo   detekt          运行Detekt代码质量检查
echo   format          格式化代码
echo   install-debug   安装Debug版本到设备
echo   full            完整构建(清理+构建+测试)
echo   help            显示此帮助信息
echo.
echo 示例:
echo   dev.bat clean          # 清理构建
echo   dev.bat build          # 构建项目
echo   dev.bat test           # 运行测试
echo   dev.bat full           # 完整构建流程
echo.
goto end

:clean
echo %INFO%清理构建缓存...%NC%
call gradlew.bat clean
if %errorlevel% neq 0 goto error
echo %SUCCESS%清理完成%NC%
goto end

:sync
echo %INFO%同步Gradle依赖...%NC%
call gradlew.bat --refresh-dependencies
if %errorlevel% neq 0 goto error
echo %SUCCESS%依赖同步完成%NC%
goto end

:build
echo %INFO%构建Debug版本...%NC%
call gradlew.bat assembleDebug
if %errorlevel% neq 0 goto error
echo %SUCCESS%构建完成%NC%
echo %INFO%APK位置: app\build\outputs\apk\debug\app-debug.apk%NC%
goto end

:release
echo %INFO%构建Release版本...%NC%
call gradlew.bat assembleRelease
if %errorlevel% neq 0 goto error
echo %SUCCESS%构建完成%NC%
echo %INFO%APK位置: app\build\outputs\apk\release\app-release.apk%NC%
goto end

:test
echo %INFO%运行所有测试...%NC%
call gradlew.bat test
if %errorlevel% neq 0 goto error
echo %SUCCESS%测试完成%NC%
echo %INFO%测试报告: app\build\reports\tests\testDebugUnitTest\index.html%NC%
goto end

:test_unit
echo %INFO%运行单元测试...%NC%
call gradlew.bat testDebugUnitTest
if %errorlevel% neq 0 goto error
echo %SUCCESS%单元测试完成%NC%
goto end

:lint
echo %INFO%运行Lint检查...%NC%
call gradlew.bat lint
if %errorlevel% neq 0 goto error
echo %SUCCESS%Lint检查完成%NC%
echo %INFO%Lint报告: app\build\reports\lint-results.html%NC%
goto end

:detekt
echo %INFO%运行Detekt代码质量检查...%NC%
call gradlew.bat detekt
if %errorlevel% neq 0 goto error
echo %SUCCESS%Detekt检查完成%NC%
goto end

:format
echo %INFO%格式化Kotlin代码...%NC%
call gradlew.bat spotlessApply
if %errorlevel% neq 0 (
    echo %WARNING%Spotless插件未配置，跳过格式化%NC%
)
echo %SUCCESS%代码格式化完成%NC%
goto end

:install_debug
echo %INFO%检查设备连接...%NC%
adb devices
echo %INFO%安装Debug版本到设备...%NC%
call gradlew.bat installDebug
if %errorlevel% neq 0 goto error
echo %SUCCESS%安装完成%NC%
goto end

:full
echo %INFO%开始完整构建流程...%NC%
call :clean
if %errorlevel% neq 0 goto error
call :sync
if %errorlevel% neq 0 goto error
call :build
if %errorlevel% neq 0 goto error
call :test
if %errorlevel% neq 0 goto error
call :lint
if %errorlevel% neq 0 goto error
echo %SUCCESS%完整构建流程完成！%NC%
goto end

:error
echo %ERROR%执行失败！错误代码: %errorlevel%%NC%
exit /b %errorlevel%

:end
endlocal
