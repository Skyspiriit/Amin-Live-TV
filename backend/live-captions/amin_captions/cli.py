from __future__ import annotations

import argparse
import datetime
import hashlib
import json
import os
import stat
import threading
from pathlib import Path

from .core import CaptionBuffer, Pairing, Source
from .media import run_worker
from .server import CaptionServer, enable_tls


def secure_state(path: Path):
    path = path.resolve()
    marker = path / ".amin-caption-state"
    if any((parent / ".git").exists() for parent in (path, *path.parents)):
        raise ValueError("Private state must be outside a Git checkout")
    for variable in ("OneDrive", "OneDriveCommercial", "OneDriveConsumer"):
        synced = os.environ.get(variable)
        if synced and path.is_relative_to(Path(synced).resolve()):
            raise ValueError("Private state must be outside synced OneDrive folders")
    # Never remove inherited ACLs from a user's existing unrelated directory.
    if path.exists() and not marker.exists() and (not path.is_dir() or any(path.iterdir())):
        raise ValueError("Use a new empty dedicated state directory")
    if marker.exists() and marker.read_text() != "amin-caption-state-v1":
        raise ValueError("Unrecognised state directory marker")
    path.mkdir(parents=True, exist_ok=True)
    marker.write_text("amin-caption-state-v1")
    if os.name == "nt":
        import subprocess
        # Restrict the newly dedicated directory to its owner; never run this on a shared directory.
        identity = subprocess.check_output(["whoami"], text=True).strip()
        subprocess.run(["icacls", str(path), "/inheritance:r", "/grant:r", f"{identity}:(OI)(CI)F"],
                       check=True, stdout=subprocess.DEVNULL)
    else:
        path.chmod(stat.S_IRWXU)


def certificate_files(state: Path):
    from cryptography import x509
    from cryptography.hazmat.primitives import hashes, serialization
    from cryptography.hazmat.primitives.asymmetric import ec
    from cryptography.x509.oid import NameOID
    cert_path, key_path = state / "certificate.pem", state / "private-key.pem"
    if not cert_path.exists() or not key_path.exists():
        key = ec.generate_private_key(ec.SECP256R1())
        name = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, "Amin TV local captions")])
        now = datetime.datetime.now(datetime.timezone.utc)
        cert = (x509.CertificateBuilder().subject_name(name).issuer_name(name).public_key(key.public_key())
                .serial_number(x509.random_serial_number()).not_valid_before(now - datetime.timedelta(minutes=1))
                .not_valid_after(now + datetime.timedelta(days=365))
                .add_extension(x509.BasicConstraints(ca=False, path_length=None), critical=True)
                .sign(key, hashes.SHA256()))
        key_path.write_bytes(key.private_bytes(serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8,
                                               serialization.NoEncryption()))
        cert_path.write_bytes(cert.public_bytes(serialization.Encoding.PEM))
        if os.name != "nt":
            key_path.chmod(0o600)
    cert = x509.load_pem_x509_certificate(cert_path.read_bytes())
    return cert_path, key_path, hashlib.sha256(cert.public_bytes(serialization.Encoding.DER)).hexdigest()


def main():
    parser = argparse.ArgumentParser(description="Experimental local, non-commercial Persian caption service")
    parser.add_argument("--config", required=True, type=Path, help="Owner-reviewed permitted media source config")
    parser.add_argument("--state", required=True, type=Path, help="New private directory OUTSIDE source/synced folders")
    parser.add_argument("--models", type=Path)
    parser.add_argument("--bind", default="127.0.0.1", help="Loopback by default; no firewall/tunnel changes")
    parser.add_argument("--port", default=8765, type=int)
    parser.add_argument("--device", default="cuda", choices=["cuda", "cpu"])
    args = parser.parse_args()
    sources = [Source(**item) for item in json.loads(args.config.read_text(encoding="utf-8"))["sources"]]
    if not sources or len(sources) > 2 or len({s.channel for s in sources}) != len(sources):
        parser.error("Configure one or two distinct approved channels")
    secure_state(args.state)
    cert, key, pin = certificate_files(args.state)
    tokens_path = args.state / "tokens.json"
    tokens = set(json.loads(tokens_path.read_text()) if tokens_path.exists() else [])
    pairing = Pairing(tokens)
    buffers = {s.channel: CaptionBuffer(s) for s in sources}

    def save_tokens(value):
        temporary = tokens_path.with_suffix(".tmp")
        temporary.write_text(json.dumps(sorted(value)), encoding="utf-8")
        temporary.replace(tokens_path)
        if os.name != "nt":
            tokens_path.chmod(0o600)

    # Load weights before advertising service availability. No dummy transcript fallback.
    from .inference import LocalModels
    models = LocalModels(device=args.device, cache=args.models)
    server = CaptionServer((args.bind, args.port), buffers, pairing, save_tokens)
    enable_tls(server, cert, key)
    stopped = threading.Event()
    workers = []
    for buffer in buffers.values():
        thread = threading.Thread(target=run_worker, args=(buffer, models, stopped,
                                  lambda metric: print(json.dumps(metric), flush=True)), daemon=True)
        thread.start()
        workers.append(thread)
    # Owner console only. Never copy the one-time code/token/key into a report or APK.
    print(f"Certificate SHA-256: {pin}", flush=True)
    print(f"One-use pairing code (5 minutes, 10 attempts): {pairing.code}", flush=True)
    print("Experimental translation; original programme audio is not modified.", flush=True)
    try:
        server.serve_forever(poll_interval=.5)
    except KeyboardInterrupt:
        pass
    finally:
        stopped.set()
        server.server_close()
        for thread in workers:
            thread.join(timeout=10)
        if not any(thread.is_alive() for thread in workers):
            models.close()


if __name__ == "__main__":
    main()
