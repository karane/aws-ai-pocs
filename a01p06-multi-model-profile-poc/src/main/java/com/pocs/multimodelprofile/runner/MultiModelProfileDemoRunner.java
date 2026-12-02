package com.pocs.multimodelprofile.runner;

import com.pocs.multimodelprofile.service.ChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;

@Component
public class MultiModelProfileDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MultiModelProfileDemoRunner.class);
    private static final String PREFIX = "[a01p06]";

    private final ChatService chatService;

    public MultiModelProfileDemoRunner(ChatService chatService) {
        this.chatService = chatService;
    }

    @Override
    public void run(String... args) {
        if (!credentialsResolvable()) {
            log.info("{} No resolvable AWS credentials found (default credentials provider chain). Skipping live chat call.", PREFIX);
            return;
        }

        log.info("{} Credentials resolved. Active provider='{}', modelId='{}'.", PREFIX, chatService.activeProvider(), chatService.activeModelId());

        try {
            String reply = chatService.chat("You are a terse assistant. Answer in one short sentence.",
                    "Say hello and name the AWS service you are running on.");
            log.info("{} Reply from '{}' ({}): '{}'", PREFIX, chatService.activeModelId(), chatService.activeProvider(), reply);
        } catch (Exception e) {
            log.warn("{} Chat call failed ({}: {}). Check model access, model ID, and IAM permissions for provider '{}'.",
                    PREFIX, e.getClass().getSimpleName(), e.getMessage(), chatService.activeProvider());
        }
    }

    private boolean credentialsResolvable() {
        try (DefaultCredentialsProvider provider = DefaultCredentialsProvider.create()) {
            provider.resolveCredentials();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
