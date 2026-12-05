#!/usr/bin/env python3
"""Apply the Najjarlaw Supabase migration with a database password.

Requires: python -m pip install pg8000
Usage:
    set SUPABASE_DB_PASSWORD=...
    python apply_supabase.py

The script connects to the Supabase session pooler. The default host is the
region detected for this project; pass --host to override.
"""
from __future__ import annotations

import argparse
import os
import ssl
import sys
from pathlib import Path

try:
    import pg8000.dbapi
except ImportError:
    sys.exit("pg8000 is missing. Run: python -m pip install pg8000")

PROJECT_REF = "tkppgneehnkxtbofonhd"
DEFAULT_HOST = "aws-1-ap-southeast-1.pooler.supabase.com"
DEFAULT_FILE = Path(__file__).resolve().parent.parent / "migrations" / "20261205000000_init.sql"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--password", default=os.environ.get("SUPABASE_DB_PASSWORD"))
    parser.add_argument("--host", default=DEFAULT_HOST)
    parser.add_argument("--port", type=int, default=5432)
    parser.add_argument("--database", default="postgres")
    parser.add_argument("--user", default=f"postgres.{PROJECT_REF}")
    parser.add_argument("--file", type=Path, default=DEFAULT_FILE)
    parser.add_argument("--verify-tls", action="store_true", help="Verify the TLS certificate")
    args = parser.parse_args()

    if not args.password:
        return int(bool(sys.stderr.write("Missing password: pass --password or set SUPABASE_DB_PASSWORD\n")))
    if not args.file.exists():
        return int(bool(sys.stderr.write(f"Migration file not found: {args.file}\n")))

    sql = args.file.read_text(encoding="utf-8")

    context = ssl.create_default_context()
    if not args.verify_tls:
        context.check_hostname = False
        context.verify_mode = ssl.CERT_NONE
        print("WARNING: TLS certificate verification is disabled (proxy/self-signed chain).")

    print(f"Connecting to {args.host}:{args.port} as {args.user} ...")
    try:
        conn = pg8000.dbapi.connect(
            user=args.user,
            host=args.host,
            port=args.port,
            database=args.database,
            password=args.password,
            timeout=20,
            ssl_context=context,
        )
    except Exception as exc:
        print(f"Connection failed: {exc}", file=sys.stderr)
        return 1

    try:
        cursor = conn.cursor()
        print(f"Applying {args.file.name} ...")
        cursor.execute(sql)
        conn.commit()
        print("Migration applied successfully.")
    except Exception as exc:
        conn.rollback()
        print(f"Migration failed: {exc}", file=sys.stderr)
        return 1
    finally:
        conn.close()

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
