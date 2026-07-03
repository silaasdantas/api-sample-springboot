package br.com.silas.creditoperationprocessor;

import br.com.silas.creditoperationprocessor.shared.config.AwsProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AwsProperties.class)
public class CreditOperationProcessorApplication {

    public static void main(String[] args) {
        SpringApplication.run(CreditOperationProcessorApplication.class, args);
    }
}
