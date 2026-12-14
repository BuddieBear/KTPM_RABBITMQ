@echo off
setlocal
cd /d "%~dp0" || exit /b 1
set "app="
if /i "%~1"=="ui" set "app=DangKyUI"
if /i "%~1"=="dangky" set "app=DangKy"
if /i "%~1"=="email" set "app=EmailService"
if /i "%~1"=="hocphi" set "app=HocPhiService"
if /i "%~1"=="tkb" set "app=ThoiKhoaBieuService"
if /i "%~1"=="thongke" set "app=ThongKeService"
if not defined app (
  echo Usage: run.cmd [ui / dangky / email / hocphi / tkb / thongke] [arguments]
  exit /b 1
)
if not exist "target\classes\vn\edu\pubsub\%app%.class" (
  call build.cmd || exit /b 1
)
for /f "tokens=2 delims=:" %%C in ('chcp') do set "oldcp=%%C"
chcp 65001 >nul
java -Dfile.encoding=UTF-8 --enable-native-access=ALL-UNNAMED -cp "target/classes;lib/*" vn.edu.pubsub.%app% %2 %3 %4 %5 %6 %7 %8 %9
set "status=%errorlevel%"
if defined oldcp chcp %oldcp% >nul
exit /b %status%
