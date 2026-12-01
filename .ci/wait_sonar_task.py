"""Wait for Sonar's background task without requiring a private-IP webhook."""
import json
import os
from pathlib import Path
import re
import sys
import time
from urllib.parse import urlencode
from urllib.request import Request, urlopen


def main():
    report = dict(line.split("=", 1) for line in
                  Path(sys.argv[1]).read_text().splitlines() if "=" in line)
    task_id = report["ceTaskId"]
    if not re.fullmatch(r"[A-Za-z0-9_-]+", task_id):
        raise ValueError("Invalid SonarQube task ID")
    # Use the Jenkins-configured server, never a URL supplied in the report.
    url = os.environ["SONAR_HOST_URL"].rstrip("/") + "/api/ce/task?" + urlencode({"id": task_id})
    token = os.environ["SONAR_AUTH_TOKEN"]
    deadline = time.monotonic() + 300
    previous = None
    while time.monotonic() < deadline:
        request = Request(url, headers={"Authorization": "Bearer " + token})
        with urlopen(request, timeout=30) as response:
            task = json.load(response)["task"]
        status = task["status"]
        if status != previous:
            print("SonarQube background task: " + status, flush=True)
            previous = status
        if status == "SUCCESS":
            return
        if status in {"FAILED", "CANCELED"}:
            raise RuntimeError("SonarQube analysis " + status)
        time.sleep(3)
    raise TimeoutError("SonarQube task did not finish within 300 seconds")


if __name__ == "__main__":
    main()
