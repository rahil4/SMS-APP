#!/usr/bin/env python3
"""Prints every failed test as a GitHub annotation, so a broken run can be read from outside."""
import glob
import xml.etree.ElementTree as ET

for path in sorted(glob.glob("app/build/test-results/**/*.xml", recursive=True)):
    try:
        root = ET.parse(path).getroot()
    except Exception:
        continue
    for case in root.iter("testcase"):
        for child in case:
            if child.tag in ("failure", "error"):
                who = "%s.%s" % (case.get("classname", ""), case.get("name", ""))
                message = (child.get("message") or "").replace("\n", " ")[:800]
                print("::error::%s: %s" % (who, message))
                body = (child.text or "").replace("\n", " ")[:1500]
                if body:
                    print("::error::%s" % body)
