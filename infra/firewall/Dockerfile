FROM nginx:1.28-alpine
RUN apk add --no-cache nftables
COPY probe.sh /probe.sh
ENTRYPOINT ["/bin/sh", "/probe.sh"]
