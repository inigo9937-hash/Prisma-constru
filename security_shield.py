"""PRISMA-ERGO Construcción — licencias, sellado, sesiones y rate limiting.

No se incluye ningún secreto de respaldo. La aplicación debe configurar
PRISMA_MASTER_SECRET y PRISMA_ADMIN_PASSWORD antes de arrancar.
"""

from __future__ import annotations

import base64
import hashlib
import hmac
import os
import threading
import time
from datetime import datetime, timezone

MASTER_SECRET = os.environ.get("PRISMA_MASTER_SECRET", "").encode("utf-8")
ADMIN_PASSWORD = os.environ.get("PRISMA_ADMIN_PASSWORD", "")
TOKEN_TTL_SECONDS = 8 * 60 * 60


def require_configuration() -> None:
    if len(MASTER_SECRET) < 32:
        raise RuntimeError(
            "PRISMA_MASTER_SECRET debe contener al menos 32 caracteres. "
            "Genera uno con: python3 -c \"import secrets; print(secrets.token_urlsafe(48))\""
        )
    if len(ADMIN_PASSWORD) < 12:
        raise RuntimeError("PRISMA_ADMIN_PASSWORD debe contener al menos 12 caracteres.")


def _norm(text: str) -> str:
    return "".join(ch for ch in (text or "").upper() if ch.isalnum())


def generate_license_key(
    org_name: str,
    plan_tier: str = "PRO",
    max_seats: int = 3,
    expires_ymd: str = "2027-12-31",
) -> str:
    require_configuration()
    tier = (_norm(plan_tier)[:4] or "PRO")
    ymd = expires_ymd.replace("-", "")[:8]
    seats = max(1, min(999, int(max_seats)))
    org_norm = _norm(org_name)[:24]
    payload = f"{tier}|{ymd}|{seats:03d}|{org_norm}".encode("utf-8")
    sig = hmac.new(MASTER_SECRET, payload, hashlib.sha256).hexdigest()[:16].upper()
    return f"PRISMA-{tier}-{ymd}-{seats:03d}S-{sig}"


def verify_license_key(license_key: str, org_name: str) -> dict:
    try:
        require_configuration()
        parts = (license_key or "").strip().upper().split("-")
        if len(parts) != 5 or parts[0] != "PRISMA" or not parts[3].endswith("S"):
            return {"valid": False, "reason": "Formato de clave inválido"}
        _, tier, ymd, seats_raw, sig_given = parts
        seats = int(seats_raw[:-1])
        org_norm = _norm(org_name)[:24]
        payload = f"{tier}|{ymd}|{seats:03d}|{org_norm}".encode("utf-8")
        expected_sig = hmac.new(MASTER_SECRET, payload, hashlib.sha256).hexdigest()[:16].upper()
        if not hmac.compare_digest(sig_given, expected_sig):
            return {"valid": False, "reason": "Firma criptográfica HMAC inválida"}
        today_ymd = datetime.now(timezone.utc).strftime("%Y%m%d")
        if ymd < today_ymd:
            return {"valid": False, "reason": f"Licencia expirada el {ymd[:4]}-{ymd[4:6]}-{ymd[6:8]}"}
        return {
            "valid": True,
            "tier": tier,
            "expires_ymd": f"{ymd[:4]}-{ymd[4:6]}-{ymd[6:8]}",
            "max_seats": seats,
            "signature": expected_sig,
        }
    except Exception as exc:
        return {"valid": False, "reason": f"Error verificando clave: {exc}"}


def generate_canary_fingerprint(license_key: str, org_name: str) -> str:
    require_configuration()
    raw = f"CANARY|{license_key}|{org_name}".encode("utf-8")
    digest = hmac.new(MASTER_SECRET, raw, hashlib.sha256).hexdigest()[:12].upper()
    return f"WM-{digest[:4]}-{digest[4:8]}-{digest[8:12]}"


def sign_report_document(
    company_name: str,
    cohort_code: str,
    icpe_score: float,
    license_ref: str,
) -> dict:
    require_configuration()
    day_stamp = datetime.now(timezone.utc).strftime("%Y-%m-%d")
    canonical = (
        f"{company_name.strip()}|{cohort_code.strip()}|{float(icpe_score):.1f}|"
        f"{license_ref.strip()}|{day_stamp}"
    )
    seal_hash = hmac.new(MASTER_SECRET, canonical.encode("utf-8"), hashlib.sha256).hexdigest().upper()
    short_seal = f"SEAL-{seal_hash[:6]}-{seal_hash[6:12]}-{seal_hash[12:18]}"
    return {
        "seal_code": short_seal,
        "sha256_prefix": seal_hash[:32],
        "issued_date": day_stamp,
        "canonical_summary": canonical,
    }


def verify_report_seal(
    company_name: str,
    cohort_code: str,
    icpe_score: float,
    license_ref: str,
    issued_date: str,
    seal_code: str,
) -> bool:
    try:
        require_configuration()
        canonical = (
            f"{company_name.strip()}|{cohort_code.strip()}|{float(icpe_score):.1f}|"
            f"{license_ref.strip()}|{issued_date.strip()}"
        )
        seal_hash = hmac.new(MASTER_SECRET, canonical.encode("utf-8"), hashlib.sha256).hexdigest().upper()
        expected = f"SEAL-{seal_hash[:6]}-{seal_hash[6:12]}-{seal_hash[12:18]}"
        return hmac.compare_digest(expected, (seal_code or "").strip().upper())
    except Exception:
        return False


def issue_admin_token(password: str) -> str | None:
    require_configuration()
    if not ADMIN_PASSWORD or not hmac.compare_digest(password or "", ADMIN_PASSWORD):
        return None
    exp = int(time.time()) + TOKEN_TTL_SECONDS
    payload = f"prisma-ergo-construction:{exp}".encode("utf-8")
    sig = hmac.new(MASTER_SECRET, payload, hashlib.sha256).hexdigest()
    raw = base64.urlsafe_b64encode(payload).rstrip(b"=").decode("ascii")
    return f"{raw}.{sig}"


def verify_admin_token(token: str) -> bool:
    try:
        require_configuration()
        raw, sig = (token or "").split(".", 1)
        padding = "=" * (-len(raw) % 4)
        payload = base64.urlsafe_b64decode(raw + padding).decode("utf-8")
        expected = hmac.new(MASTER_SECRET, payload.encode("utf-8"), hashlib.sha256).hexdigest()
        if not hmac.compare_digest(sig, expected) or not payload.startswith("prisma-ergo-construction:"):
            return False
        return int(payload.rsplit(":", 1)[1]) >= int(time.time())
    except Exception:
        return False


class SlidingRateLimiter:
    """Limitador en memoria con limpieza acotada de claves antiguas."""

    def __init__(self, max_keys: int = 10000):
        self._lock = threading.Lock()
        self._hits: dict[str, list[float]] = {}
        self._max_keys = max_keys
        self._last_cleanup = 0.0

    def allow(self, bucket_key: str, limit: int, window_sec: int = 60) -> tuple[bool, int]:
        now = time.time()
        cutoff = now - window_sec
        with self._lock:
            if now - self._last_cleanup > 300:
                stale = [key for key, vals in self._hits.items() if not vals or vals[-1] <= cutoff]
                for key in stale:
                    self._hits.pop(key, None)
                self._last_cleanup = now
            if len(self._hits) >= self._max_keys and bucket_key not in self._hits:
                oldest = min(self._hits, key=lambda k: self._hits[k][-1] if self._hits[k] else 0)
                self._hits.pop(oldest, None)
            arr = [t for t in self._hits.get(bucket_key, []) if t > cutoff]
            if len(arr) >= limit:
                self._hits[bucket_key] = arr
                return False, len(arr)
            arr.append(now)
            self._hits[bucket_key] = arr
            return True, len(arr)
