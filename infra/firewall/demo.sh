#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
compose() { docker compose -f compose.yml --profile demo "$@"; }

compose build -q firewall-demo
compose config --format json | python3 -c '
import json, sys
config = json.load(sys.stdin)
services = {name: set(s["networks"]) for name, s in sorted(config["services"].items()) if "networks" in s}
for network, options in sorted(config["networks"].items()):
    members = [name for name, networks in services.items() if network in networks]
    print(network, "internal" if options.get("internal") else "bridge", " ↔ ".join(members), sep="  ")
print("\nСвязность сетей Compose    + разрешено    – запрещено")
print(" "*14, *[f"{i:2}" for i in range(1,len(services)+1)])
for i,(name,networks) in enumerate(services.items(),1):
    print(f"{i:2} {name:11}", *[" ·" if peer==name else " +" if networks & other else " –" for peer,other in services.items()])
for name, service in config["services"].items():
    for port in service.get("ports",[]):
        print(port["host_ip"],port["published"],"→",name,port["target"])
'
# Resolve the target from inside its permitted segment, then test that same IP from nginx.
db=$(compose exec -T analyzer getent ahostsv4 db1 | awk 'NR==1 {print $1}')
test -n "$db"
compose exec -T analyzer timeout 4 bash -ec 'exec 3<>/dev/tcp/"$1"/5432' _ "$db"
echo "ALLOW analyzer → db1 ($db:5432)"
compose run --rm --no-deps -T firewall-demo "$db"
