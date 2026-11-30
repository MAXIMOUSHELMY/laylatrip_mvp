"""Create a backend-only source ZIP. No generated build output enters the ZIP."""
import hashlib
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "build" / "handover-delivery" / "LaylaTrip-backend-handover.zip"
ROOT_FILES = (
    ".env.example", ".gitattributes", ".gitignore", "build.gradle", "settings.gradle",
    "gradlew", "gradlew.bat", "start-local.ps1", "run-integration-tests.ps1", "README.md",
)
HANDOVER = (
    "README.md", "SETUP.md", "FLOWS.md", "ADMIN.md", "CLIENT.md", "backend.env.example",
    "openapi.json", "examples.json", "dtos.ts", "generate.py", "package_backend.py",
    "LaylaTrip.postman_collection.json", "Local.postman_environment.json",
)

def selected_files():
    for name in ROOT_FILES:
        yield ROOT / name
    yield from ROOT.glob("LAYLATRIP-*.md")
    yield ROOT / "LAYLATRIP-OPENAPI.json"
    for name in HANDOVER:
        yield ROOT / "frontend-handover" / name
    for directory, suffixes in {
        "src": {".java",".sql",".properties",".js",".html"},
        "gradle/wrapper": {".jar",".properties"},
        "scripts": {".py"},
        ".github/workflows": {".yml",".yaml"},
    }.items():
        yield from (p for p in (ROOT / directory).rglob("*") if p.is_file() and p.suffix in suffixes)

def main():
    files = {}
    for path in selected_files():
        relative = path.relative_to(ROOT)
        if path.is_symlink() or not path.resolve().is_relative_to(ROOT):
            raise ValueError(f"Non-workspace file in delivery selection: {relative}")
        if any(part.lower() in {"ssx",".git",".gradle",".idea",".vscode","__pycache__","node_modules"}
               for part in relative.parts):
            raise ValueError(f"Excluded path in delivery selection: {relative}")
        if (path.stem.lower() in {"credentials", "secrets"} or ".env." in path.name.lower()) and path.name not in {".env.example", "backend.env.example"}:
            raise ValueError(f"Potential secret file in delivery selection: {relative}")
        files[relative.as_posix()] = path
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(OUTPUT, "w", compression=ZIP_DEFLATED) as archive:
        for name,path in sorted(files.items()):
            archive.write(path, f"LaylaTrip-backend/{name}")
    with ZipFile(OUTPUT) as archive:
        assert archive.testzip() is None
        assert len(archive.namelist()) == len(files)
    digest = hashlib.sha256(OUTPUT.read_bytes()).hexdigest()
    OUTPUT.with_suffix(".zip.sha256").write_text(f"{digest}  {OUTPUT.name}\n",encoding="ascii")
    print(f"{OUTPUT.relative_to(ROOT)} ({len(files)} files)")

if __name__ == "__main__":
    main()
