package com.facturationservice.demo.config;

import io.micrometer.core.instrument.Clock;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import io.prometheus.metrics.model.registry.PrometheusRegistry;
import io.prometheus.metrics.tracer.common.SpanContext;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.actuate.autoconfigure.endpoint.condition.ConditionalOnAvailableEndpoint;
import org.springframework.boot.micrometer.metrics.autoconfigure.export.prometheus.PrometheusScrapeEndpoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.util.Properties;

@Configuration(proxyBeanMethods = false)
public class PrometheusConfig {

    @Bean
    public PrometheusRegistry prometheusRegistry() {
        return new PrometheusRegistry();
    }

    @Bean
    public io.micrometer.prometheusmetrics.PrometheusConfig prometheusMetricsConfig(Environment environment) {
        return new io.micrometer.prometheusmetrics.PrometheusConfig() {
            @Override
            public String get(String key) {
                String boot4Style = environment.getProperty("management.prometheus.metrics.export." + key);
                if (boot4Style != null) {
                    return boot4Style;
                }
                return environment.getProperty("management.metrics.export.prometheus." + key);
            }

            @Override
            public boolean descriptions() {
                return environment.getProperty("management.prometheus.metrics.export.descriptions",
                        Boolean.class, true);
            }
        };
    }

    @Bean
    public PrometheusMeterRegistry prometheusMeterRegistry(
            io.micrometer.prometheusmetrics.PrometheusConfig prometheusConfig,
            PrometheusRegistry prometheusRegistry,
            ObjectProvider<SpanContext> spanContextProvider) {
        return new PrometheusMeterRegistry(prometheusConfig, prometheusRegistry, Clock.SYSTEM,
                spanContextProvider.getIfAvailable());
    }

    @Bean
    @ConditionalOnAvailableEndpoint(endpoint = PrometheusScrapeEndpoint.class)
    public PrometheusScrapeEndpoint prometheusScrapeEndpoint(PrometheusRegistry prometheusRegistry) {
        return new PrometheusScrapeEndpoint(prometheusRegistry, new Properties());
    }
}
