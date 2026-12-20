package bdj.hkb.sansadhan.notification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.services.sns.SnsClient;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@EnabledIfEnvironmentVariable(
        named = "RUN_AWS_TESTS",
        matches = "true"
)
class SnsIntegrationTest {

    @Autowired
    private SnsClient snsClient;

    @Test
    void shouldCreateAndDeleteTopic() {

        String topicArn = snsClient.createTopic(request ->
                request.name(
                        "rail-sansadhan-test-" + UUID.randomUUID()
                )
        ).topicArn();

        try {
            assertNotNull(topicArn);
            System.out.println("Created topic: " + topicArn);
        } finally {
            snsClient.deleteTopic(request ->
                    request.topicArn(topicArn)
            );
        }
    }
}
