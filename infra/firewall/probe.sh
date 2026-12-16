#!/bin/sh
set -eu

status() {
    curl --noproxy '*' -sS -o /dev/null --max-time 5 -w '%{http_code}' http://127.0.0.1/api/hello
}
check() {
    actual=$(status)
    echo "frontend → analyzer  HTTP $actual"
    test "$actual" = "$1"
}

check 200
# Only a timeout proves isolation. A broken command or refused connection is a failed demo.
result=0
connected=$(curl --noproxy '*' -s -o /dev/null --connect-timeout 2 --max-time 4 -w '%{num_connects}' "http://$1:5432/") || result=$?
[ "$result:$connected" = 28:0 ] || { echo "Expected TCP timeout, got curl exit $result" >&2; exit 1; }
echo "DENY frontend → db1 ($1:5432)"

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
check 502
rules=$(nft list table inet "$table")
echo "$rules"
echo "$rules" | grep -Eq 'counter packets [1-9]'
cleanup
trap - EXIT
check 200
