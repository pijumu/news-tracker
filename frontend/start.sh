#!/bin/sh
set -eu

# Fail closed if Compose didn't attach the two expected interfaces.
for device in web0 api0; do
    if [ ! -e "/sys/class/net/$device" ]; then
        echo "Missing $device. Start frontend via infra/compose.yml." >&2
        exit 1
    fi
done

nft -f /etc/nginx/firewall.nft
# Nginx reopens the Docker log pipe after switching to its unprivileged user.
if [ -p /dev/stdout ]; then chown nginx /dev/stdout; fi
exec setpriv --reuid=nginx --regid=nginx --clear-groups --bounding-set=-all \
    --no-new-privs nginx -e stderr -g 'daemon off;'
