package dev.lumenmp.backend;

import dev.lumenmp.backend.security.ApiKeyCommand;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableReactiveMongoRepositories;
import org.springframework.data.redis.repository.configuration.EnableRedisRepositories;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
@EnableReactiveMongoRepositories
@EnableRedisRepositories
public class BackendApplication {

    public static void main(String[] args) {
        final SpringApplication application = new SpringApplication(BackendApplication.class);
        if (ApiKeyCommand.isRequested(new DefaultApplicationArguments(args))) {
            application.setWebApplicationType(WebApplicationType.NONE);
        }
        application.run(args);
    }
}
