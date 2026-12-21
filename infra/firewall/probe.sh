#!/bin/sh
set -eu

check() {
    expected=$1 method=$2 path=$3
    shift 3
    actual=$(curl --noproxy '*' -sS -o /dev/null --max-time 8 -w '%{http_code}' \
        -X "$method" "http://127.0.0.1:8088$path" "$@")
    echo "$method $path $*  HTTP $actual (expected $expected)"
    test "$actual" = "$expected"
}

check 200 GET /
check 200 GET /api/hello
check 403 GET / -H 'Host: unknown.invalid'
check 405 POST /api/companies
check 404 GET /api/internal
check 404 GET /actuator/health

denied_out() {
    nft list counter inet news_frontend denied_out | awk '/packets/ {print $2}'
}
before=$(denied_out)
result=0
connected=$(curl --noproxy '*' -s -o /dev/null --connect-timeout 2 --max-time 4 -w '%{num_connects}' "http://$1:5432/") || result=$?
[ "$result:$connected" = 28:0 ] || { echo "Expected TCP timeout, got curl exit $result" >&2; exit 1; }
after=$(denied_out)
[ "$after" -gt "$before" ] || { echo "denied_out did not increase" >&2; exit 1; }
echo "DENY frontend → db1 ($1:5432)  denied_out $before → $after"
[ "${2:-}" != --check ] || exit 0

# Only our own table in the frontend network namespace. The element expires even on SIGKILL.
table="nt_demo_$(od -An -N4 -tx4 /dev/urandom | tr -d ' ')"
cleanup() { nft delete table inet "$table"; }
trap 'exit 1' HUP INT TERM
trap cleanup EXIT
nft -f - <<RULES
create table inet $table
add set inet $table blocked { type inet_service; flags timeout; }
add chain inet $table output { type filter hook output priority -5; policy accept; }
add rule inet $table output tcp dport @blocked counter reject with tcp reset
add element inet $table blocked { 8080 timeout 12s }
RULES
check 502 GET /api/hello
check 200 GET /
check 405 POST /api/companies
rules=$(nft list table inet "$table")
echo "$rules"
echo "$rules" | grep -Eq 'counter packets [1-9]'
cleanup
trap - EXIT
check 200 GET /api/hello
