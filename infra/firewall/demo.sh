#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
compose() { docker compose -f compose.yml --profile demo "$@"; }

case "$*" in
    ""|--check) ;;
    *) echo "Usage: $0 [--check]" >&2; exit 2 ;;
esac

compose build -q firewall-demo
compose config --format json | python3 -c '
import json, sys
from http.client import HTTPConnection
config = json.load(sys.stdin)
services = {name: set(s["networks"]) for name, s in sorted(config["services"].items()) if "networks" in s}
for network, options in sorted(config["networks"].items()):
    members = [name for name, networks in services.items() if network in networks]
    print(network, "internal" if options.get("internal") else "bridge", " ↔ ".join(members), sep="  ")
print("\nСети Compose    + есть общая сеть    – нет общей сети    (до правил nftables)")
print(" "*14, *[f"{i:2}" for i in range(1,len(services)+1)])
for i,(name,networks) in enumerate(services.items(),1):
    print(f"{i:2} {name:11}", *[" ·" if peer==name else " +" if networks & other else " –" for peer,other in services.items()])
for name, service in config["services"].items():
    for port in service.get("ports",[]):
        print(port["host_ip"],port["published"],"→",name,port["target"])

web = HTTPConnection("127.0.0.1", 8180, timeout=8)
web.request("GET", "/api/hello")
status = web.getresponse().status
web.close()
print(f"GET http://127.0.0.1:8180/api/hello  HTTP {status}")
if status != 200:
    sys.exit("Дождитесь запуска frontend и analyzer")
'
# Resolve the target from inside its permitted segment, then test that same IP from nginx.
db=$(compose exec -T analyzer getent ahostsv4 db1 | awk 'NR==1 {print $1}')
test -n "$db"
compose exec -T analyzer timeout 4 bash -ec 'exec 3<>/dev/tcp/"$1"/5432' _ "$db"
echo "ALLOW analyzer → db1 ($db:5432)"

# A shared segment does not grant permission to initiate the reverse connection.
denied_in() {
    compose exec -T frontend nft list counter inet news_frontend denied_in | awk '/packets/ {print $2}'
}
before=$(denied_in)
result=0
compose exec -T analyzer timeout 2 bash -ec 'exec 3<>/dev/tcp/frontend/8088' || result=$?
after=$(denied_in)
[ "$result" = 124 ] && [ "$after" -gt "$before" ] || {
    echo "Expected inbound timeout and an increase in denied_in ($before → $after)" >&2
    exit 1
}
echo "DENY analyzer → frontend:8088  denied_in $before → $after"
compose run --rm --no-deps -T firewall-demo "$db" "$@"
