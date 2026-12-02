@echo off
chcp 65001 >nul
REM ============================================================
REM  Servidor Olfy SEM MySQL (usa um arquivo SQLite) - para testes
REM  Usa o PHP que ja vem no XAMPP. Deixe esta janela aberta.
REM  Dois cliques neste arquivo. Se faltar a chave do Stripe,
REM  ele pergunta (so tecle Enter para usar o modo demonstracao).
REM ============================================================
set STRIPE_SECRET=sk_test_COLE_SUA_CHAVE_AQUI
set OLFY_DB_DSN=sqlite:auto
set OLFY_BASE_URL=http://10.0.2.2:8000
set RASTREIO_PROVIDER=demo

if "%STRIPE_SECRET%"=="sk_test_COLE_SUA_CHAVE_AQUI" (
  set /p STRIPE_SECRET=Cole sua chave sk_test_... e tecle Enter (ou so Enter para pular): 
)
if "%STRIPE_SECRET%"=="" set STRIPE_SECRET=sk_test_COLE_SUA_CHAVE_AQUI

set PHP=C:\xampp\php\php.exe
if not exist "%PHP%" set PHP=php

echo.
echo Servidor Olfy em http://localhost:8000  (o emulador acessa por http://10.0.2.2:8000)
echo Teste no navegador: http://localhost:8000/ping.php
"%PHP%" -S 127.0.0.1:8000 -t "%~dp0."
pause
