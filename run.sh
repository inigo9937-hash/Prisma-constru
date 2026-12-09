#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

python3 -m py_compile server.py security_shield.py qr_svg.py ergonomics.py
node --check public/app.js
node --check public/algorithms.js
node --check public/protection.js
node --check public/sw.js
node --check scripts/obfuscate_algorithms.js
python3 -m unittest discover -s tests -p "test_*.py" -v
node tests/test_algorithms.js
