FROM postgres:17-trixie
RUN apt-get update && apt-get install -y --no-install-recommends patroni python3-etcd python3-psycopg2 \
    && rm -rf /var/lib/apt/lists/* \
    && install -d -o postgres -g postgres /var/lib/patroni
COPY patroni.yml /etc/patroni.yml
COPY bootstrap.sh /usr/local/bin/bootstrap
USER postgres
ENTRYPOINT ["patroni", "/etc/patroni.yml"]
