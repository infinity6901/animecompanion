#!/usr/bin/env python3
import os, sys, glob, datetime

artifacts = sys.argv[1] if len(sys.argv) > 1 else 'artifacts'
out_dir = sys.argv[2] if len(sys.argv) > 2 else 'report-out'
os.makedirs(out_dir, exist_ok=True)

version = os.environ.get('VERSION_NAME', 'unknown')
job_results = os.environ.get('JOB_RESULTS', '{}')
strict_lint = os.environ.get('STRICT_LINT', 'false')

def read_tsvs(pattern):
    rows = []
    for p in sorted(glob.glob(os.path.join(artifacts, pattern), recursive=True)):
        try:
            line = open(p, encoding='utf-8', errors='ignore').read().strip().split('\n')[0]
            parts = line.split('\t')
            if len(parts) >= 4:
                rows.append({'id':parts[0],'status':parts[1],'rc':parts[2],'desc':parts[3],'file':p})
        except Exception:
            pass
    return rows

all_rows = read_tsvs('**/ci-status/*.tsv')
# classify rows by source path/id
device = []
build = []
release = []
seen = set()
for r in all_rows:
    key = (r['id'], r['status'], r['desc'])
    if key in seen:
        continue
    seen.add(key)
    p = r['file'].replace('\\','/').lower()
    if r['id'].startswith('device-') or '/device-test-logs/' in p or '/device-out/ci-status/' in p:
        device.append(r)
    elif r['id'].startswith('release-') or '/release-build-logs/' in p:
        release.append(r)
    else:
        build.append(r)

def status_of(rows, id_):
    for r in rows:
        if r['id']==id_:
            return r['status']
    return 'NOT RUN'

def overall(rows):
    if any(r['status']=='FAIL' for r in rows):
        # lint fail is tolerated when strict_lint false
        hard = [r for r in rows if r['status']=='FAIL' and not (r['id']=='lint' and strict_lint!='true')]
        return 'FAIL' if hard else 'PASS (with warnings)'
    if rows: return 'PASS'
    return 'NOT RUN'

now = datetime.datetime.utcnow().strftime('%Y-%m-%d %H:%M:%SZ')

# Map plan-like rows (adapted to this app)
manifest_status = 'PASS' if status_of(build,'manifest')=='PASS' and status_of(build,'manifest-content')=='PASS' else (status_of(build,'manifest') if status_of(build,'manifest')!='NOT RUN' else status_of(build,'manifest-content'))
plan_rows = [
    ('1.1 Dependency resolution', status_of(build,'dependencies'), 'Gradle dependency resolution for debug compile classpath'),
    ('1.1 Kotlin/Java compilation', status_of(build,'compile'), 'Compile debug Kotlin/Java'),
    ('1.1 Resource processing', status_of(build,'resources'), 'processDebugResources'),
    ('1.1 Manifest merge/validation', manifest_status, 'Merged manifest parsed; launcher activity present'),
    ('1.1 Debug APK packaging', status_of(build,'debug-apk'), 'assembleDebug'),
    ('1.1 APK verification', status_of(build,'apk-verify'), 'Package name + signature verified (aapt2/apksigner)'),
    ('1.2 Unit tests', status_of(build,'unit-tests'), 'testDebugUnitTest (or NOT RUN if none)'),
    ('1.3 Android Lint', status_of(build,'lint'), 'lintDebug (strict_lint=' + strict_lint + ')'),
    ('1.3 Static review hints', 'NOT RUN' if not glob.glob(os.path.join(artifacts,'**/static-review/*'), recursive=True) else 'PASS', 'Heuristic grep only (informational)'),
    ('1.4 Release APK build', status_of(release,'release-apk'), 'assembleRelease'),
    ('1.4 Release APK verification', status_of(release,'release-apk-verify'), 'Package name + signature verified (aapt2/apksigner)'),
    ('2.x Instrumented tests (connected)', 'NOT RUN', 'No instrumented tests in project; not executed'),
    ('2.x Install + cold launch (emulator)', status_of(device,'device-install') if status_of(device,'device-launch')=='NOT RUN' else status_of(device,'device-launch'), 'adb install + am start'),
    ('2.x Background/foreground lifecycle', status_of(device,'device-background'), 'HOME + relaunch cycles'),
    ('2.x Rotation', status_of(device,'device-rotation'), 'user_rotation toggle cycles'),
    ('2.x Lock/unlock', status_of(device,'device-lock'), 'sleep/wakeup/dismiss-keyguard cycles'),
    ('2.x Process restart', status_of(device,'device-restart'), 'force-stop + relaunch'),
    ('2.x Monkey smoke', status_of(device,'device-monkey'), 'adb monkey (small deterministic run)'),
    ('2.x Crash/ANR log scan', status_of(device,'device-crash-scan'), 'logcat scanned for FATAL EXCEPTION/ANR'),
    ('2.x Real audio/hardware validation', 'NOT RUN', 'Requires real device/human; never auto-passed'),
]

lines = []
lines.append(f"# QA Report - AnimeDotCom Reborn v{version}")
lines.append('')
lines.append(f"Generated: {now}")
lines.append(f"Commit/Run context: workflow run on GitHub Actions")
lines.append('')
lines.append('## Job results')
lines.append('')
lines.append('```json')
lines.append(job_results)
lines.append('```')
lines.append('')
lines.append('## Plan/status matrix')
lines.append('')
lines.append('| Check | Status | Notes |')
lines.append('|---|---|---|')
for name, st, note in plan_rows:
    lines.append(f'| {name} | {st} | {note} |')
lines.append('')
lines.append('## Gate 1 recorded checks')
lines.append('')
if build:
    lines.append('| id | status | rc | description |')
    lines.append('|---|---|---:|---|')
    for r in build:
        lines.append(f"| {r['id']} | {r['status']} | {r['rc']} | {r['desc']} |")
else:
    lines.append('_No Gate 1 status files found._')
lines.append('')
lines.append('## Release build recorded checks')
lines.append('')
if release:
    lines.append('| id | status | rc | description |')
    lines.append('|---|---|---:|---|')
    for r in release:
        lines.append(f"| {r['id']} | {r['status']} | {r['rc']} | {r['desc']} |")
else:
    lines.append('_No release-build status files found (release build may have been skipped)._')
lines.append('')
lines.append('## Device/emulator recorded checks')
lines.append('')
if device:
    lines.append('| id | status | rc | description |')
    lines.append('|---|---|---:|---|')
    for r in device:
        lines.append(f"| {r['id']} | {r['status']} | {r['rc']} | {r['desc']} |")
else:
    lines.append('_No device test status files found (device tests may have been skipped)._')
lines.append('')
lines.append('## Release-readiness gates')
lines.append('')
gate1_ok = all(r['status'] in ('PASS',) for r in build if not (r['id']=='lint' and strict_lint!='true')) and any(r['id']=='debug-apk' and r['status']=='PASS' for r in build)
release_ok = (not release) or all(r['status']=='PASS' for r in release)
device_ok = bool(device) and all(r['status']=='PASS' for r in device)
device_ran = bool(device)
lines.append(f'- Gate 1 (CI build/tests/lint): {"PASS" if gate1_ok else "FAIL/INCOMPLETE"}')
lines.append(f'- Release build/signing verification: {"PASS" if release_ok and any(r["id"]=="release-apk" for r in release) else ("NOT RUN" if not release else "FAIL/INCOMPLETE")}')
lines.append(f'- Gate 2 (emulator smoke/lifecycle): {"PASS" if device_ok else ("NOT RUN" if not device_ran else "FAIL/INCOMPLETE")}')
lines.append('- Gate 3 (real-device manual QA): NOT RUN (requires human/device)')
lines.append('- Gate 4 (audio/hardware/perf stress): NOT RUN (requires human/device/hardware)')
lines.append('')
lines.append('Release rule: this automated run does NOT clear manual device/audio gates.')
lines.append('')

open(os.path.join(out_dir,'qa-report.md'),'w',encoding='utf-8').write('\n'.join(lines))

# Failure report
fails = [r for r in build+release+device if r['status']=='FAIL']
fr = []
fr.append(f"# Failure Report - AnimeDotCom Reborn v{version}")
fr.append('')
fr.append(f"Generated: {now}")
fr.append('')
fr.append(f"Overall: {'FAIL' if fails else 'PASS / NO FAILURES RECORDED'}")
fr.append('')
if fails:
    fr.append('## Failures')
    fr.append('')
    for r in fails:
        fr.append(f"- **{r['id']}**: {r['desc']} (rc={r['rc']})")
        fr.append(f"  - source: `{r['file']}`")
else:
    fr.append('No failing checks were recorded by CI scripts.')
fr.append('')
fr.append('## Notes')
fr.append('')
fr.append('- Lint failures may be non-blocking when `strict_lint=false` (see QA report).')
fr.append('- Device/audio/manual checks marked NOT RUN are not failures; they were not executed.')
fr.append('')
open(os.path.join(out_dir,'failure-report.md'),'w',encoding='utf-8').write('\n'.join(fr))
print('ok')
