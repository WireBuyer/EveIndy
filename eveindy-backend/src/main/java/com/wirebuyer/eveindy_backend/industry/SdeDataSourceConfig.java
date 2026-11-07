package com.wirebuyer.eveindy_backend.industry;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

// used to connect to another datasource.
// have to use @qualifier to use this db as per
// https://docs.spring.io/spring-boot/how-to/data-access.html#howto.data-access.configure-two-datasources
@Configuration(proxyBeanMethods = false)
public class SdeDataSourceConfig {

    @Bean(defaultCandidate = false)
    @Qualifier("sde")
    @ConfigurationProperties("app.sde-db")
    DriverManagerDataSource sdeDataSource() {
        return new DriverManagerDataSource();
    }
}
