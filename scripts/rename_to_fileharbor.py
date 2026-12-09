from pathlib import Path
import os

ROOT = Path(__file__).resolve().parents[1]
SCRIPT = Path(__file__).resolve()
EXCLUDED_DIRS = {
    ".git", ".gradle", ".idea", ".kotlin", ".codebuddy",
    "build", "out", "node_modules",
}

REPLACEMENTS = [
    ("FileObersersKm", "FileHarbor"),
    ("FileObserversKm", "FileHarbor"),
    ("fileobserverskm", "fileharbor"),
    ("FileObservers", "FileHarbor"),
    ("FileObserver", "FileHarbor"),
    ("fileobservers", "fileharbor"),
    ("fileobserver", "fileharbor"),
    ("/fo/", "/fh/"),
    ("FO/decompile", "FH/decompile"),
    ("0x464F", "0x4648"),
    ("'FO'", "'FH'"),
    ("fo-", "fh-"),
]

changed_files = []
renamed_dirs = []

for dirpath, dirnames, filenames in os.walk(ROOT):
    dirnames[:] = [d for d in dirnames if d not in EXCLUDED_DIRS]
    for name in filenames:
        path = Path(dirpath) / name
        if path.resolve() == SCRIPT:
            continue
        try:
            text = path.read_text(encoding="utf-8")
        except (UnicodeDecodeError, OSError):
            continue
        updated = text
        for old, new in REPLACEMENTS:
            updated = updated.replace(old, new)
        if updated != text:
            path.write_text(updated, encoding="utf-8")
            changed_files.append(path.relative_to(ROOT))
    for name in dirnames[:]:
        if name == "fileobservers":
            renamed_dirs.append(Path(dirpath) / name)

for path in sorted(renamed_dirs, key=lambda p: len(p.parts), reverse=True):
    target = path.with_name("fileharbor")
    if not target.exists():
        path.rename(target)

zh_strings = ROOT / "shared/src/commonMain/composeResources/values-zh/strings.xml"
if zh_strings.exists():
    text = zh_strings.read_text(encoding="utf-8")
    text = text.replace(
        '<string name="app_name">FileHarbor</string>',
        '<string name="app_name">文件港</string>',
    )
    zh_strings.write_text(text, encoding="utf-8")

print(f"changed files: {len(changed_files)}")
print(f"renamed dirs: {len(renamed_dirs)}")
