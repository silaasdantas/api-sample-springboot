package br.com.creditoperationprocessor;

import br.com.creditoperationprocessor.shared.config.AwsProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties(AwsProperties.class)
@EnableScheduling
public class CreditOperationProcessorApplication {

    public static void main(String[] args) {
        SpringApplication.run(CreditOperationProcessorApplication.class, args);
    }
}
