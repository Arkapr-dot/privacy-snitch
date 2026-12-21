"""Turns failed tests from `am instrument -r` into GitHub annotations."""
import os
import re
import sys

name, path = sys.argv[1:]
api = os.environ.get("API", "?")
text = open(path, encoding="utf-8", errors="replace").read()
found = False
for block in re.split(r"^INSTRUMENTATION_STATUS_CODE: ", text, flags=re.M):
    stack = re.search(r"^INSTRUMENTATION_STATUS: stack=(.*?)(?=^INSTRUMENTATION_STATUS: |\Z)", block, re.M | re.S)
    test = re.search(r"^INSTRUMENTATION_STATUS: test=(.*)$", block, re.M)
    # Skipped tests carry the exception of their assumption.
    if stack and "AssumptionViolatedException" not in stack[1].split("\n")[0]:
        found = True
        lines = stack[1].strip().split("\n")
        own = [line for line in lines if line.strip().startswith("at com.privacysnitch")][:3]
        lines = [line for line in lines if not line.strip().startswith("at ")][:12] + own
        message = "\n".join(lines).replace("%", "%25").replace("\n", "%0A")
        print(f"::error title=Android API {api}: {name} {test[1] if test else ''}::{message}")
if not found:
    message = text[-1500:].replace("%", "%25").replace("\n", "%0A")
    print(f"::error title=Android API {api}: {name} did not finish::{message}")
