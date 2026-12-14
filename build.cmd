@echo off
setlocal
cd /d "%~dp0" || exit /b 1
if not exist lib mkdir lib
if not exist target\classes mkdir target\classes
for %%A in (
  com/rabbitmq/amqp-client/5.22.0/amqp-client-5.22.0.jar
  com/google/code/gson/gson/2.11.0/gson-2.11.0.jar
  org/xerial/sqlite-jdbc/3.46.1.0/sqlite-jdbc-3.46.1.0.jar
  org/slf4j/slf4j-api/1.7.36/slf4j-api-1.7.36.jar
  org/slf4j/slf4j-simple/1.7.36/slf4j-simple-1.7.36.jar
) do (
  if not exist "lib\%%~nxA" (
    echo Downloading %%~nxA
    curl.exe -fsSL --retry 2 "https://repo.maven.apache.org/maven2/%%A" -o "lib\%%~nxA.part" || exit /b 1
    ren "lib\%%~nxA.part" "%%~nxA" || exit /b 1
  )
)
javac --release 17 -encoding UTF-8 -cp "lib/*" -d target/classes src\main\java\vn\edu\pubsub\*.java || exit /b 1
echo BUILD SUCCESS
