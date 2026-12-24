#!/usr/bin/env python3
"""Prints every test outcome as a GitHub annotation, so a broken run can be read from outside."""
import glob
import xml.etree.ElementTree as ET

for path in sorted(glob.glob("app/build/test-results/**/*.xml", recursive=True)):
    try:
        root = ET.parse(path).getroot()
    except Exception:
        continue
    for case in root.iter("testcase"):
        who = "%s.%s" % (case.get("classname", ""), case.get("name", ""))
        failure = next((c for c in case if c.tag in ("failure", "error")), None)
        if failure is None:
            print("::notice::%s passed" % who)
            continue
        message = (failure.get("message") or "").replace("\n", " ")[:800]
        print("::error::%s: %s" % (who, message))
        body = (failure.text or "").replace("\n", " ")[:1500]
        if body:
            print("::error::%s" % body)
