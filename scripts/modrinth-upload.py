#!/usr/bin/env python3
import argparse
import json
import os
import sys
import urllib.error
import urllib.request
import uuid
from pathlib import Path

API_BASE = "https://api.modrinth.com/v2"
USER_AGENT = "Orbitary/Bits-ModrinthUpload (https://github.com/Orbitary/Bits)"
PLATFORMS = {
    "fabric": ("xyz.orbitary.bits.fabric", "fabric", ["fabric"], [("P7dR8mSH", "required")]),
    "paper": ("xyz.orbitary.bits.paper", "bundle", ["paper"], []),
    "velocity": ("xyz.orbitary.bits.velocity", "bundle", ["velocity"], []),
}
SUMMARY = "A multi-platform Minecraft utility library, providing a consistent API for building Paper, Velocity and Fabric projects."
CATEGORIES = ["library", "utility"]
SOURCE_URL = "https://github.com/Orbitary/Bits"
ISSUES_URL = "https://github.com/Orbitary/Bits/issues"
WIKI_URL = "https://github.com/Orbitary/Bits/"
LICENSE_ID = "LGPL-3.0-or-later"


def parse_args():
    parser = argparse.ArgumentParser(description="Upload Bits release artifacts to Modrinth.")
    parser.add_argument("--version", help="Bits version, e.g. 0.2.0 (default: gradle.properties)")
    parser.add_argument("--project-id", default=os.environ.get("MODRINTH_PROJECT_ID", "8ZZ61TMj"))
    parser.add_argument("--platforms", default="fabric,paper,velocity")
    parser.add_argument("--mc-versions", default="26.1,26.2,26.3,26.4")
    parser.add_argument("--nexus-base", default="https://repo.bitsquidd.xyz/repository/bit/")
    parser.add_argument("--changelog", default=os.environ.get("MODRINTH_CHANGELOG", ""))
    parser.add_argument("--sync-project", action="store_true", help="Also sync summary, body, categories, links and license from this repo")
    parser.add_argument("--dry-run", action="store_true")
    return parser.parse_args()


def default_version():
    props = Path(__file__).resolve().parent.parent / "gradle.properties"
    for line in props.read_text(encoding="utf-8").splitlines():
        if line.startswith("version="):
            return line.split("=", 1)[1].strip()
    raise SystemExit("Could not read version from gradle.properties; pass --version")


def request(method, url, token=None, body=None, headers=None):
    req = urllib.request.Request(url, data=body, method=method)
    req.add_header("User-Agent", USER_AGENT)
    if token:
        req.add_header("Authorization", token)
    for key, value in (headers or {}).items():
        req.add_header(key, value)
    try:
        with urllib.request.urlopen(req) as resp:
            return resp.status, resp.read()
    except urllib.error.HTTPError as e:
        return e.code, e.read()


def artifact_url(nexus_base, platform, version, mc):
    group, artifact, _, _ = PLATFORMS[platform]
    path = "/".join(group.split(".")) + f"/{artifact}/{version}-{mc}/{artifact}-{version}-{mc}.jar"
    return nexus_base.rstrip("/") + "/" + path


def download(url):
    status, body = request("GET", url)
    if status != 200:
        raise IOError(f"HTTP {status} for {url}")
    return body


def existing_versions(project_id, token):
    status, body = request("GET", f"{API_BASE}/project/{project_id}/version", token)
    if status != 200:
        raise SystemExit(f"Listing Modrinth versions failed (HTTP {status}): {body.decode('utf-8', 'replace')}")
    return {v.get("version_number") for v in json.loads(body)}


def upload(project_id, token, data, jar_name, jar_bytes):
    boundary = uuid.uuid4().hex
    parts = []
    parts.append(
        f"--{boundary}\r\nContent-Disposition: form-data; name=\"data\"\r\nContent-Type: application/json\r\n\r\n{json.dumps(data)}\r\n".encode()
    )
    parts.append(
        f"--{boundary}\r\nContent-Disposition: form-data; name=\"file0\"; filename=\"{jar_name}\"\r\nContent-Type: application/java-archive\r\n\r\n".encode()
        + jar_bytes
        + b"\r\n"
    )
    parts.append(f"--{boundary}--\r\n".encode())
    body = b"".join(parts)
    return request(
        "POST",
        f"{API_BASE}/version",
        token,
        body,
        {"Content-Type": f"multipart/form-data; boundary={boundary}"},
    )


def sync_project(project_id, token, version):
    status, body = request("GET", f"{API_BASE}/project/{project_id}", token)
    if status != 200:
        print(f"WARN project sync skipped: fetching project failed (HTTP {status})")
        return
    project_type = json.loads(body).get("project_type")
    payload = {
        "description": SUMMARY,
        "categories": CATEGORIES,
        "source_url": SOURCE_URL,
        "issues_url": ISSUES_URL,
        "wiki_url": WIKI_URL,
        "license_id": LICENSE_ID,
    }
    body_path = Path(__file__).resolve().parent.parent / "README.md"
    if body_path.exists():
        body = body_path.read_text(encoding="utf-8").replace("0.2.0", version)
        if body.startswith("<div"):
            end = body.find("</div>")
            if end != -1:
                body = body[end + len("</div>"):].lstrip()
                if body.startswith("* * *"):
                    body = body.split("\n", 1)[1].lstrip() if "\n" in body else body
        payload["body"] = body
    else:
        print(f"WARN project sync: {body_path} not found, keeping existing body")
    if project_type == "mod":
        payload["client_side"] = "optional"
        payload["server_side"] = "optional"
    elif project_type == "plugin":
        payload["client_side"] = "unsupported"
        payload["server_side"] = "required"
    status, body = request(
        "PATCH",
        f"{API_BASE}/project/{project_id}",
        token,
        json.dumps(payload).encode(),
        {"Content-Type": "application/json"},
    )
    if status in (200, 204):
        print(f"ok   project sync ({project_type}): summary, body, categories, links, license updated")
    else:
        print(f"WARN project sync failed (HTTP {status}): {body.decode('utf-8', 'replace')[:500]}")


def latest_mc(mc_versions):
    return max(mc_versions, key=lambda v: tuple(int(p) for p in v.split(".")))


def sync_featured(project_id, token, version, platforms, mc_versions):
    status, body = request("GET", f"{API_BASE}/project/{project_id}/version", token)
    if status != 200:
        print(f"WARN featured sync skipped: listing versions failed (HTTP {status})")
        return
    desired = {f"{version}-{latest_mc(mc_versions)}-{platform}" for platform in platforms}
    for v in json.loads(body):
        want = v.get("version_number") in desired
        if bool(v.get("featured")) != want:
            patch_status, patch_body = request(
                "PATCH",
                f"{API_BASE}/version/{v.get('id')}",
                token,
                json.dumps({"featured": want}).encode(),
                {"Content-Type": "application/json"},
            )
            label = f"{'feature' if want else 'unfeature'} {v.get('version_number')}"
            if patch_status in (200, 204):
                print(f"ok   featured sync: {label}")
            else:
                print(f"WARN featured sync: {label} failed (HTTP {patch_status}): {patch_body.decode('utf-8', 'replace')[:500]}")


def main():
    args = parse_args()
    version = args.version or default_version()
    platforms = [p.strip() for p in args.platforms.split(",") if p.strip()]
    mc_versions = [m.strip() for m in args.mc_versions.split(",") if m.strip()]
    unknown = [p for p in platforms if p not in PLATFORMS]
    if unknown:
        raise SystemExit(f"Unknown platform(s): {', '.join(unknown)}")

    token = os.environ.get("MODRINTH_TOKEN", "")
    if not args.dry_run and not token:
        print("error: MODRINTH_TOKEN is not set. Add it as a GitHub Actions secret on this repository.", file=sys.stderr)
        return 2

    if args.dry_run and args.sync_project:
        print(f"dry-run project sync: would PATCH summary, body (README.md with version {version}), categories {CATEGORIES}, source/issues links, license {LICENSE_ID}")

    existing = set()
    if not args.dry_run:
        existing = existing_versions(args.project_id, token)
        if args.sync_project:
            sync_project(args.project_id, token, version)

    failures = 0
    for mc in mc_versions:
        for platform in platforms:
            _, artifact, loaders, dependencies = PLATFORMS[platform]
            version_number = f"{version}-{mc}-{platform}"
            url = artifact_url(args.nexus_base, platform, version, mc)
            label = f"{platform} {mc} ({version_number})"
            if version_number in existing:
                print(f"skip {label}: already on Modrinth")
                continue
            if args.dry_run:
                print(f"dry-run {label}: would download {url} and upload as version {version_number}")
                continue
            try:
                jar_bytes = download(url)
            except Exception as e:
                failures += 1
                print(f"FAIL {label}: download failed: {e}")
                continue
            changelog = f"Bits {version} for Minecraft {mc} ({platform}).\n\n" + (args.changelog or "See the GitHub release for full changelog.")
            data = {
                "name": f"Bits {version} ({platform} {mc})",
                "version_number": version_number,
                "changelog": changelog,
                "dependencies": [
                    {"project_id": project_id, "dependency_type": dep_type}
                    for project_id, dep_type in dependencies
                ],
                "game_versions": [mc],
                "version_type": "beta" if mc == "26.4" else "release",
                "loaders": loaders,
                "featured": False,
                "status": "listed",
                "project_id": args.project_id,
                "file_parts": ["file0"],
            }
            status, body = upload(args.project_id, token, data, f"{artifact}-{version}-{mc}.jar", jar_bytes)
            if status in (200, 201):
                print(f"ok   {label}: uploaded")
            else:
                failures += 1
                print(f"FAIL {label}: HTTP {status}: {body.decode('utf-8', 'replace')[:500]}")

    if args.dry_run:
        print(f"dry-run featured sync: would feature {version}-{latest_mc(mc_versions)}-<platform> for {platforms} and unfeature all others")
    else:
        sync_featured(args.project_id, token, version, platforms, mc_versions)

    if failures:
        print(f"{failures} upload(s) failed")
        return 1
    print("done")
    return 0


if __name__ == "__main__":
    sys.exit(main())
