#!/usr/bin/env python3
"""Prepare the 14.02 Afterglow host with a PS4HEN (not GoldHEN) payload."""
from __future__ import annotations
import hashlib
import re
import shutil
import sys
from pathlib import Path

EXPECTED_MD5 = "e7df7fb94e58a1b4a4a5e7dda4f190e1"
SOURCE_FILES = (
    "index.html", "jb.html", "style.css", "launch.js", "meme.png",
    "jb.js", "core.js", "mem.js", "int64.js", "ps4_offsets.js",
    "afterglow.js",
)

def md5(path: Path) -> str:
    h = hashlib.md5()
    with path.open("rb") as f:
        for block in iter(lambda: f.read(1024 * 1024), b""):
            h.update(block)
    return h.hexdigest()

def main() -> None:
    if len(sys.argv) != 4:
        raise SystemExit("usage: prepare_afterglow.py UPSTREAM_DIR ASSETS_WWW REPO_ROOT")
    upstream, assets_www, repo_root = map(Path, sys.argv[1:])
    source_payload = upstream / "hen.bin"
    if not source_payload.is_file():
        raise SystemExit("Upstream PS4HEN payload is missing")
    actual = md5(source_payload)
    if actual != EXPECTED_MD5:
        raise SystemExit(f"Refusing unexpected payload: md5={actual}, expected={EXPECTED_MD5}")

    root_payload = repo_root / "PlatinumHen.bin"
    shutil.copyfile(source_payload, root_payload)
    if md5(root_payload) != EXPECTED_MD5:
        raise SystemExit("Root PlatinumHen.bin verification failed")

    dest = assets_www / "afterglow"
    if dest.exists():
        shutil.rmtree(dest)
    dest.mkdir(parents=True)
    for name in SOURCE_FILES:
        src = upstream / name
        if not src.is_file():
            raise SystemExit(f"Missing required Afterglow file: {name}")
        shutil.copy2(src, dest / name)

    shutil.copyfile(root_payload, dest / "PlatinumHen.bin")
    for license_name in ("LICENSE", "LICENSE-raw13g"):
        src = upstream / license_name
        if src.is_file():
            shutil.copy2(src, dest / license_name)

    page = (dest / "index.html").read_text(encoding="utf-8")
    page = page.replace("<title>afterglow</title>", "<title>PlatinumHen</title>")
    page = page.replace('<div id="brand"><b>afterglow</b></div>',
                        '<div id="brand"><b>PlatinumHen</b></div>')
    page = re.sub(
        r'\s*<label class="opt">\s*<input type="radio" name="payload" value="goldhen" checked />\s*<span>GoldHEN</span>\s*</label>',
        "", page, flags=re.S
    )
    page = page.replace('value="hen" />', 'value="hen" checked />')
    page = page.replace("<span>ps4-hen</span>", "<span>PlatinumHen</span>")
    (dest / "index.html").write_text(page, encoding="utf-8")

    launch = (dest / "launch.js").read_text(encoding="utf-8")
    launch = re.sub(
        r'var TARGET = \{[\s\S]*?\};',
        'var TARGET = {\n  hen: "log=1&afterglow=run&payload=PlatinumHen.bin",\n};',
        launch, count=1
    )
    launch = launch.replace('return radio ? radio.value : "goldhen";',
                            'return radio ? radio.value : "hen";')
    (dest / "launch.js").write_text(launch, encoding="utf-8")

    jb = (dest / "jb.js").read_text(encoding="utf-8")
    jb = jb.replace("hen.bin|goldhen.bin (per ?mode)", "PlatinumHen.bin")
    (dest / "jb.js").write_text(jb, encoding="utf-8")

    offsets = (dest / "ps4_offsets.js").read_text(encoding="utf-8")
    offsets = offsets.replace('payload: "goldhen.bin"', 'payload: "PlatinumHen.bin"')
    offsets = offsets.replace("patched-GoldHEN KP'd 2/2", "PS4HEN baseline")
    offsets = offsets.replace("payload=hen.bin|goldhen.bin", "payload=PlatinumHen.bin")
    (dest / "ps4_offsets.js").write_text(offsets, encoding="utf-8")

    # This build only accepts the raw PS4HEN payload; no other loader path.
    ag = (dest / "afterglow.js").read_text(encoding="utf-8")
    old = '''  const want = (ctx.params && ctx.params.get("payload"));
  const mode = (ctx.params && ctx.params.get("mode")) || "";
  if (want !== "") {
    iface.payload = (mode === "goldhen")
      ? await loadEnabler(want || "goldhen.bin", k, kbase, hostFree)
      : await loadPayload(want || "hen.bin");
  }'''
    new = '''  const want = (ctx.params && ctx.params.get("payload"));
  if (want) {
    if (want !== "PlatinumHen.bin") {
      return failOut("[payload] refusing anything except PlatinumHen.bin");
    }
    iface.payload = await loadPayload(want);
  }'''
    if old not in ag:
        raise SystemExit("Could not safely replace the upstream payload dispatch")
    ag = ag.replace(old, new, 1)

    # Remove the dormant composite-image/GoldHEN loader implementation too:
    # PlatinumHen is the only permitted payload route in the packaged host.
    removals = (
        (r"(?ms)^const GH = \{\n.*?^\};\n", "GH constants"),
        (r"(?ms)^const GH_STEPS = \[\n.*?^\];\n", "GH step table"),
        (r"(?ms)^async function loadEnabler\([^\n]*\) \{\n.*?^\}\n", "composite loader"),
        (r"(?ms)^async function loadGoldhen\([^\n]*\) \{\n.*?^\}\n", "GoldHEN image loader"),
        (r"(?ms)^async function runPatchSet\([^\n]*\) \{\n.*?^\}\n", "GoldHEN patch-set loader"),
    )
    for pattern, label in removals:
        ag, count = re.subn(pattern, "", ag, count=1)
        if count != 1:
            raise SystemExit(f"Could not safely remove {label}")

    # Remove upstream comments that describe the removed loader path.
    ag = re.sub(
        r"(?s)/\*.*?\*/",
        lambda match: "" if re.search(r"GoldHEN|goldhen", match.group(), re.I) else match.group(),
        ag,
    )
    ag = re.sub(r"(?m)^.*(?:GoldHEN|goldhen).*(?:\n|$)", "", ag, flags=re.I)
    if re.search(r"loadEnabler|loadGoldhen|runPatchSet|GH_STEPS|goldhen", ag, re.I):
        raise SystemExit("GoldHEN loader code remains in the packaged host")
    (dest / "afterglow.js").write_text(ag, encoding="utf-8")

    files = [*SOURCE_FILES, "PlatinumHen.bin"]
    lines = ["CACHE MANIFEST", "# generated by PlatinumHen build", ""]
    for name in files:
        p = dest / name
        digest = hashlib.sha256(p.read_bytes()).hexdigest()[:32]
        lines.append(f"{name} #{digest}")
    lines += ["", "FALLBACK:", "jb.html jb.html", "", "NETWORK:", "*", ""]
    (dest / "cache.appcache").write_text("\n".join(lines), encoding="utf-8")

    if (dest / "goldhen.bin").exists():
        raise SystemExit("GoldHEN payload unexpectedly present in PlatinumHen assets")
    if not (dest / "PlatinumHen.bin").is_file():
        raise SystemExit("PlatinumHen.bin was not staged into APK assets")
    print(f"Prepared PlatinumHen.bin: {root_payload.stat().st_size} bytes; md5={actual}")
    print(f"Prepared PS4 host at {dest}")

if __name__ == "__main__":
    main()
