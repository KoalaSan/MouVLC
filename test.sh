#!/bin/sh
set -eu
# Always use local, synthetic tests; no provider requests.
cd "$(dirname "$0")"
sh check.sh
python3 -m unittest pruebas.test_gtfs
