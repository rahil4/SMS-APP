#!/usr/bin/env python3
"""Prints test outcomes as GitHub annotations, so a broken run can be read from outside.

Failures come first (a step may only write fifty annotations, and an early pass must never
push a failure out of view). The slowest passing tests follow, so a run that merely crawls
points at the tests eating the time.
"""
import glob
import xml.etree.ElementTree as ET

results = []
for path in sorted(glob.glob("app/build/test-results/**/*.xml", recursive=True)):
    try:
        root = ET.parse(path).getroot()
    except Exception:
        continue
    for case in root.iter("testcase"):
        who = "%s.%s" % (case.get("classname", ""), case.get("name", ""))
        failure = next((c for c in case if c.tag in ("failure", "error")), None)
        try:
            seconds = float(case.get("time") or 0)
        except ValueError:
            seconds = 0.0
        results.append((who, failure, seconds))

failed = [r for r in results if r[1] is not None]
passed = [r for r in results if r[1] is None]
print("::error::TOTAL %d passed, %d failed, %d tests" % (len(passed), len(failed), len(results)))
for who, failure, _ in failed:
    message = (failure.get("message") or "").replace("\n", " ")[:800]
    print("::error::%s: %s" % (who, message))
    body = (failure.text or "").replace("\n", " ")[:1500]
    if body:
        print("::error::%s" % body)
for who, _, seconds in sorted(passed, key=lambda r: -r[2])[:8]:
    print("::notice::%s passed in %.1fs" % (who, seconds))
