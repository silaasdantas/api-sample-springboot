package br.com.creditoperationprocessor.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration
public class SqsConfig {

    @Bean
    SqsClient sqsClient(AwsProperties properties) {
        var builder = SqsClient.builder()
                .region(Region.of(properties.region()));

        if (properties.endpointOverride() != null) {
            builder.endpointOverride(properties.endpointOverride());
        }

        if (properties.credentials() != null) {
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(properties.credentials().accessKey(), properties.credentials().secretKey())));
        } else {
            builder.credentialsProvider(DefaultCredentialsProvider.builder().build());
        }

        return builder.build();
    }
}
