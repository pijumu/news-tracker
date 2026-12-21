FROM nginx:1.28-alpine
RUN apk add --no-cache nftables setpriv
COPY nginx.conf analyzer.conf firewall.nft /etc/nginx/
COPY start.sh /usr/local/bin/start.sh
COPY public/ /srv/ui/
ENTRYPOINT ["/bin/sh", "/usr/local/bin/start.sh"]
