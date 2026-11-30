# Prints a pass/fail table from the JUnit XML files of one run.
import sys, glob, xml.etree.ElementTree as ET

run_dir = sys.argv[1]
for browser in ["chromium", "firefox"]:
    total = failed = 0
    failed_tests = []
    for f in sorted(glob.glob(f"{run_dir}/{browser}/TEST-*.xml")):
        for case in ET.parse(f).getroot().iter("testcase"):
            total += 1
            if case.find("failure") is not None or case.find("error") is not None:
                failed += 1
                failed_tests.append(case.get("name"))
    if total == 0:
        continue
    passed = total - failed
    print(f"{browser}: {total} run, {passed} passed, {failed} failed, pass rate {100 * passed / total:.1f}%")
    for name in failed_tests:
        print("   FAILED:", name)
