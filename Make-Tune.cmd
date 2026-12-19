@echo off
setlocal
cd /d "%~dp0" || exit /b 1
if exist Tune.apk goto verify
copy /b installer\Tune.part00+installer\Tune.part01+installer\Tune.part02+installer\Tune.part03+installer\Tune.part04+installer\Tune.part05+installer\Tune.part06+installer\Tune.part07+installer\Tune.part08+installer\Tune.part09 Tune.apk
if errorlevel 1 goto fail
:verify
powershell.exe -NoProfile -Command "if ((Get-FileHash -Algorithm SHA256 -LiteralPath 'Tune.apk' -ErrorAction Stop).Hash -ne '2348e4b6ccedc6c7535785306728e1392cfe53440993039bc3129f88f063a805') {exit 1}"
if errorlevel 1 goto fail
echo Verified Tune.apk. Copy it to your Android phone.
pause
exit /b 0
:fail
echo Could not verify Tune.apk. Extract the full ZIP to a fresh folder and try again.
pause
exit /b 1
