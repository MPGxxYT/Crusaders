@echo off
echo Generating config wrappers from source files...
echo No compilation needed!
echo.

set WRAPPER_PLUGIN=C:\Users\YTCMP\Desktop\Code-Projects\Java\Minecraft\Plugin\Bukkit\Paper\Libraries\config-wrapper-maven-plugin\target\classes

REM Remove trailing backslash from directory path
set PROJECT_DIR=%~dp0
set PROJECT_DIR=%PROJECT_DIR:~0,-1%

java -cp "%WRAPPER_PLUGIN%" me.mortaldev.maven.config.SourceBasedWrapperGenerator "%PROJECT_DIR%"

echo.
if %ERRORLEVEL% EQU 0 (
    echo Success!
) else (
    echo Failed with error code %ERRORLEVEL%
)
pause