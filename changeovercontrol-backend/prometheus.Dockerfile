FROM prom/prometheus:v2.54.1

USER root

COPY ./config/prometheus.yml /etc/prometheus/prometheus.template.yml
COPY ./config/prometheus-entrypoint.sh /prometheus-entrypoint.sh
RUN chmod +x /prometheus-entrypoint.sh && \
    chown 65534:65534 /etc/prometheus /etc/prometheus/prometheus.template.yml /prometheus-entrypoint.sh

USER nobody

ENTRYPOINT ["/prometheus-entrypoint.sh"]
