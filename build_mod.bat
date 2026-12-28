@echo off
echo === Сборка SporeColonies (.jar) ===
echo Нужна установленная Java 17 и интернет для первого скачивания Forge.
if not exist gradlew.bat (
    echo Сначала выполните: gradle wrapper (или откройте папку в IntelliJ IDEA)
    pause
    exit /b 1
)
call gradlew.bat build
echo Готовый .jar лежит в папке build\libs\
pause
