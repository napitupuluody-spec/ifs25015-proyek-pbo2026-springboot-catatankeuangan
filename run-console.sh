#!/usr/bin/env bash
# Menjalankan Catatan Keuangan edisi konsol (tanpa Spring/DB/web).
# Pemakaian: ./run-console.sh [lokasi-file-data]   (default: data/transaksi.tsv)
set -e
cd "$(dirname "$0")"
if [ ! -d target/classes ]; then
  ./mvnw -q -DskipTests compile
fi
exec java -cp target/classes org.delcom.ifs25015springbootcatatankeuangan.framework.console.ConsoleApp "$@"
