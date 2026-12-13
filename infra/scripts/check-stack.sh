#!/bin/bash
# Run on LXC 1. Walks the LT-1042 scenario through Nginx and checks the network rules.
PROXY="https://localhost:80"
LXC3=10.0.3.127

pass() { echo "PASS  $1"; }
fail() { echo "FAIL  $1"; }

check() {   # check "<name>" <url>
    code=$(curl -sk -o /dev/null -w '%{http_code}' "$2")
    [ "$code" = "200" ] && pass "$1 ($code)" || fail "$1 ($code)"
}

echo "== Scenario through HTTPS =="
check "API health"           "$PROXY/api/health"
check "Laptop LT-1042"       "$PROXY/api/laptops/LT-1042"
check "LT-1042 tickets"      "$PROXY/api/laptops/LT-1042/tickets"
check "Agreement PDF"        "$PROXY/api/agreements/1/file"
check "Guide search 'after'" "$PROXY/api/guides?q=after"
check "After-hours guide"    "$PROXY/api/guides/after-hours-support"

echo "== Plain HTTP is redirected to HTTPS =="
code=$(curl -s -o /dev/null -w '%{http_code}' "http://localhost:80/api/health")
[ "$code" = "301" ] && pass "HTTP -> HTTPS redirect" || fail "HTTP redirect (got $code)"

echo "== Database must NOT be reachable from LXC 1 =="
if timeout 3 bash -c "echo > /dev/tcp/$LXC3/3306" 2>/dev/null; then
    fail "LXC 3 port 3306 is open to LXC 1"
else
    pass "LXC 3 port 3306 is closed to LXC 1"
fi
