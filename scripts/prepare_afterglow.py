#!/usr/bin/env python3
"""Prepare the 14.02 Afterglow host with a PS4HEN (not GoldHEN) payload."""
from __future__ import annotations
import hashlib
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

PAYLOAD_README = "README.md"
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
    # Accept only the patched binary whose digest is explicitly published by
    # upstream. This follows new upstream payload releases without accepting
    # the known-bad, unpatched binary.
    readme_path = upstream / PAYLOAD_README
    if not readme_path.is_file():
        raise SystemExit("Upstream README is missing; cannot verify payload provenance")
    readme = readme_path.read_text(encoding="utf-8")
    patched = re.search(
        r"md5sum\s+hen\.bin\s+#\s*([0-9a-f]{32})\s+\(patched\)",
        readme, re.I
    )
    unpatched = re.search(
        r"([0-9a-f]{32})\s*=\s*upstream,\s*do not use",
        readme, re.I
    )
    if not patched or not unpatched:
        raise SystemExit("Upstream README no longer documents patched and unpatched hen.bin hashes")
    expected_md5 = patched.group(1).lower()
    forbidden_md5 = unpatched.group(1).lower()
    actual = md5(source_payload)
    if actual != expected_md5 or actual == forbidden_md5:
        raise SystemExit(
            f"Refusing unverified or unpatched payload: md5={actual}; "
            f"upstream patched={expected_md5}; unpatched={forbidden_md5}"
        )

    upstream_commit = subprocess.check_output(
        ["git", "-C", str(upstream), "rev-parse", "HEAD"], text=True
    ).strip()
    if not re.fullmatch(r"[0-9a-f]{40}", upstream_commit):
        raise SystemExit("Could not identify the exact upstream commit")

    root_payload = repo_root / "PlatinumHen.bin"
    shutil.copyfile(source_payload, root_payload)
    if md5(root_payload) != expected_md5:
        raise SystemExit("Root PlatinumHen.bin verification failed")
    payload_sha256 = hashlib.sha256(root_payload.read_bytes()).hexdigest()
    build_info = (
        "payload_name=PlatinumHen.bin\n"
        "payload_source=well0nez/afterglow-web:main\n"
        f"upstream_commit={upstream_commit}\n"
        f"payload_md5={actual}\n"
        f"payload_sha256={payload_sha256}\n"
        "payload_variant=patched-PS4HEN\n"
    )
    (repo_root / "PlatinumHen-build-info.txt").write_text(build_info, encoding="utf-8")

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
    (dest / "build-info.txt").write_text(build_info, encoding="utf-8")
    for license_name in ("LICENSE", "LICENSE-raw13g"):
        src = upstream / license_name
        if src.is_file():
            shutil.copy2(src, dest / license_name)

    # Rebrand the PS4 browser UI with a matching dark-violet PlatinumHen skin.
    with (dest / "style.css").open("a", encoding="utf-8") as css_file:
        css_file.write("\n\n" + r"""
/* PlatinumHen violet glass theme */
:root{--bg:#080511;--panel:#100a20;--sunk:#0b0717;--line:#34205b;--fg:#e9e2ff;--bright:#fff;--dim:#b4a2d8;--faint:#776694;--ok:#c6a0ff;--bad:#ff7fae;--warn:#ffd18a;--sans:Inter,"Segoe UI",system-ui,sans-serif;--mono:"SFMono-Regular",Consolas,"DejaVu Sans Mono",monospace}
html,body{background:radial-gradient(ellipse at 50% -18%,#482078 0%,#170d2d 38%,#080511 78%) fixed;color:var(--fg)}
#brand{padding:15px 12px;border-bottom:1px solid #56318b;background:rgba(12,7,24,.94);box-shadow:0 8px 30px #0008}
#brand b{color:#fff;font-size:19px;letter-spacing:.2em;text-shadow:0 0 22px #b77aff99}
.shell{gap:26px}.panel{width:min(360px,92vw);padding:24px;border:1px solid #56318b;border-radius:18px;background:linear-gradient(145deg,#1b1031ee,#0e091cee);box-shadow:0 18px 55px #0008,inset 0 1px #ffffff12}
.lede{color:#c0a8e8}.opt{border-color:#3a275d;border-radius:12px;background:#160e29;transition:border-color .18s,background .18s,transform .18s}.opt:hover{border-color:#a875ff;background:#211239;transform:translateY(-1px)}.opt input{accent-color:#b78aff}.opt-auto{border-color:#513777}
.btn{border:1px solid #c29aff;border-radius:12px;background:linear-gradient(110deg,#8d4de0,#c18aff);color:#10071d;box-shadow:0 8px 28px #8b4cdd55}.btn:hover,.btn:focus{border-color:#ead7ff;box-shadow:0 0 0 3px #a66bff33,0 8px 30px #8b4cdd77}
.count{color:#d0aaff}#spin{border-color:#34205b;border-top-color:#c08aff;box-shadow:0 0 24px #9a5cff55}body.done #msg{color:#d1a8ff;text-shadow:0 0 22px #9c5aff88}
body.log #wrap{padding:16px 20px 30px}body.log #state{color:#eadcff;text-shadow:0 0 20px #a66bff55}
body.log #out{border:1px solid #54317f;border-radius:12px;background:linear-gradient(145deg,#0c0718,#120b23);color:#e6dcff;box-shadow:inset 0 0 35px #6e35aa18}
#ramBox{border-bottom:1px solid #56318b;background:#0d071a;color:#c6a0ff}.ok{color:#d0a4ff}.bad{color:#ff85ad}.warn{color:#ffd18a}code{color:#d0a4ff}.byline{color:#76628f}
""" + "\n")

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

    # setFirmware() also writes a GoldHEN-only address into GH. The GH
    # constants are intentionally removed above, so remove that stale write
    # as well; otherwise the PS4 browser throws "Can't find variable: GH"
    # before it can continue with the PlatinumHen payload path.
    ag, count = re.subn(r"(?m)^\s*GH\.rvaKmem\s*=\s*f\.ghKmem;\s*\n", "", ag, count=1)
    if count != 1:
        raise SystemExit("Could not remove the stale GoldHEN GH reference from setFirmware()")
    if re.search(r"\bGH(?:_STEPS)?\b", ag):
        raise SystemExit("GoldHEN GH symbol reference remains in the PlatinumHen host")

    # Remove upstream comments that describe the removed loader path.
    ag = re.sub(
        r"(?s)/\*.*?\*/",
        lambda match: "" if re.search(r"GoldHEN|goldhen", match.group(), re.I) else match.group(),
        ag,
    )
    ag = re.sub(r"(?m)^.*(?:GoldHEN|goldhen).*(?:\n|$)", "", ag, flags=re.I)
    if re.search(r"loadEnabler|loadGoldhen|runPatchSet|GH_STEPS|goldhen", ag, re.I):
        raise SystemExit("GoldHEN loader code remains in the packaged host")
    # Report the actual APM allocation failure. The upstream condition
    # previously labelled every pre-spray failure as an exhausted boot,
    # even when /dev/apm clone-open or a kevent operation was the cause.
    old_apm = """    if (!found) {
      if (r === null && shot.sprayed === 0) {
        say("    no free apm unit left -- this boot is spent, reboot the console.");
      } else {
        say("    the spray did not take");
        STATE.retry = true;
      }
      return false;
    }"""
    new_apm = """    if (!found) {
      if (r === null && shot.sprayed === 0) {
        say("    APM allocation failed before the spray: " + (shot.why || "no reason reported"));
        if (shot.why && shot.why.indexOf("no apm unit among") === 0) {
          say("    the APM unit scan found no available unit; fully reboot the PS4 before another attempt.");
        } else {
          say("    this is not proof that the boot is spent; check the APM error above before retrying.");
        }
      } else {
        say("    the spray did not take");
        STATE.retry = true;
      }
      return false;
    }"""
    if old_apm not in ag:
        raise SystemExit("Could not find the expected APM failure-reporting block")
    ag = ag.replace(old_apm, new_apm, 1)

    # Only print the requested success banner after loadPayload() confirms
    # that its pthread was actually started. A merely completed kernel stage
    # must never be reported as a loaded PlatinumHen payload.
    old_done = '''  say("done -- jailbroken, rwx open, syscall 11 is a kexec gate"
      + (iface.payload ? ", enabler running" : ""));
  return iface;'''
    new_done = '''  if (iface.payload) {
    say("PlatinumHen Loaded! V1");
  } else {
    say("PlatinumHen payload did not start -- no success reported");
  }
  return iface;'''
    if old_done not in ag:
        raise SystemExit("Could not find the expected payload completion message")
    ag = ag.replace(old_done, new_done, 1)

    (dest / "afterglow.js").write_text(ag, encoding="utf-8")

    files = [*SOURCE_FILES, "PlatinumHen.bin", "build-info.txt"]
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
    print(f"Prepared PlatinumHen.bin: {root_payload.stat().st_size} bytes")
    print(f"Upstream commit: {upstream_commit}")
    print(f"MD5: {actual}")
    print(f"SHA-256: {payload_sha256}")
    print(f"Prepared PS4 host at {dest}")

if __name__ == "__main__":
    main()
