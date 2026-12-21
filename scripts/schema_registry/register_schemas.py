#!/usr/bin/env python3
"""Register Avro schemas to Schema Registry and enforce compatibility mode.

By default sets per-subject compatibility to BACKWARD_TRANSITIVE (a consumer on the
new schema can read data written with every earlier version). Use --compatibility to override
(NONE / BACKWARD / BACKWARD_TRANSITIVE / FORWARD / FORWARD_TRANSITIVE / FULL / FULL_TRANSITIVE).
"""
import argparse
import json
from pathlib import Path
from urllib import error, request

CONTENT_TYPE = "application/vnd.schemaregistry.v1+json"


def _put_subject_compatibility(registry_url: str, subject: str, level: str) -> None:
    body = json.dumps({"compatibility": level}).encode("utf-8")
    url = f"{registry_url.rstrip('/')}/config/{subject}"
    req = request.Request(url, data=body, method="PUT", headers={"Content-Type": CONTENT_TYPE})
    with request.urlopen(req, timeout=15) as response:
        payload = response.read().decode("utf-8")
        print(f"Compatibility {subject} -> {level}: {payload}")


def _delete_subject(registry_url: str, subject: str) -> None:
    """Soft- then hard-deletes a subject so it can be registered from scratch.

    Only used with --reset. A namespace or field-type change makes the new schema
    incompatible with what is already registered, and Schema Registry rightly
    refuses it — which is what breaks a second `compose up` after a contract has
    been reshaped. Locally the registry is disposable, so dropping the subject is
    the correct answer; in a real environment the refusal is the point and this
    flag must not be used.
    """
    base = f"{registry_url.rstrip('/')}/subjects/{subject}"
    for suffix in ("", "?permanent=true"):
        try:
            req = request.Request(base + suffix, method="DELETE")
            request.urlopen(req, timeout=15).close()
        except error.HTTPError as e:
            # 404 means it was never there, which is the state we wanted anyway.
            if e.code != 404:
                raise


def _register_schema(registry_url: str, subject: str, schema_path: Path) -> None:
    schema_json = json.loads(schema_path.read_text(encoding="utf-8"))
    body = json.dumps({"schema": json.dumps(schema_json)}).encode("utf-8")
    url = f"{registry_url.rstrip('/')}/subjects/{subject}/versions"
    req = request.Request(url, data=body, headers={"Content-Type": CONTENT_TYPE})
    try:
        with request.urlopen(req, timeout=15) as response:
            payload = response.read().decode("utf-8")
            print(f"Registered {schema_path} -> {subject}: {payload}")
    except error.HTTPError as e:
        details = e.read().decode("utf-8", errors="replace")
        hint = ""
        if e.code == 409:
            hint = (
                "\n  This subject already holds an incompatible schema. If the contract was "
                "reshaped (a renamed namespace or a changed field type), re-run with --reset "
                "to drop the subject locally. Never use --reset against a shared registry."
            )
        raise SystemExit(
            f"Failed to register {schema_path} -> {subject}: HTTP {e.code} {details}{hint}"
        ) from e


def main() -> int:
    parser = argparse.ArgumentParser(description="Register Avro schemas from contracts/ directory.")
    parser.add_argument("--schemas-dir", default="contracts", help="Root directory with Avro schemas.")
    parser.add_argument(
        "--registry-url",
        default="http://localhost:8081",
        help="Schema Registry URL (e.g., http://localhost:8081).",
    )
    parser.add_argument(
        "--compatibility",
        default="BACKWARD_TRANSITIVE",
        choices=[
            "NONE",
            "BACKWARD",
            "BACKWARD_TRANSITIVE",
            "FORWARD",
            "FORWARD_TRANSITIVE",
            "FULL",
            "FULL_TRANSITIVE",
        ],
        help="Per-subject compatibility level enforced before registration.",
    )
    parser.add_argument(
        "--reset",
        action="store_true",
        help="Delete each subject before registering. Local development only.",
    )
    args = parser.parse_args()

    schemas_dir = Path(args.schemas_dir)
    if not schemas_dir.exists():
        raise SystemExit(f"Schemas directory not found: {schemas_dir}")

    for schema_path in sorted(schemas_dir.rglob("*.avsc")):
        parts = schema_path.parts
        try:
            topic = parts[parts.index("contracts") + 2]
        except (ValueError, IndexError):
            raise SystemExit(f"Unexpected schema path layout: {schema_path}")

        subject = f"{topic}-value"
        if args.reset:
            _delete_subject(args.registry_url, subject)
        _put_subject_compatibility(args.registry_url, subject, args.compatibility)
        _register_schema(args.registry_url, subject, schema_path)

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
