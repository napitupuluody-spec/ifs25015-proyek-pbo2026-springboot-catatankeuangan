@echo off
rem Menjalankan Catatan Keuangan edisi konsol (tanpa Spring/DB/web).
rem Pemakaian: run-console.bat [lokasi-file-data]   (default: data\transaksi.tsv)
cd /d "%~dp0"
if not exist target\classes call mvnw.cmd -q -DskipTests compile
java -cp target\classes org.delcom.ifs25015springbootcatatankeuangan.framework.console.ConsoleApp %*
