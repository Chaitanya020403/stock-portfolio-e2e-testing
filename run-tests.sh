#!/bin/bash
# Runs the E2E tests on Chromium and Firefox and saves the results.
# Usage: ./run-tests.sh run1     (results go to test-results/run1/)

RUN=${1:-latest}

for BROWSER in chromium firefox; do
    echo "=== Running tests on $BROWSER ==="
    mvn -q test -Dbrowser=$BROWSER > /dev/null 2>&1
    mkdir -p test-results/$RUN/$BROWSER
    cp target/surefire-reports/TEST-*.xml test-results/$RUN/$BROWSER/
    cp -r target/screenshots/$BROWSER test-results/$RUN/$BROWSER/screenshots
    rm -rf target/screenshots/$BROWSER
done

python3 summary.py test-results/$RUN
