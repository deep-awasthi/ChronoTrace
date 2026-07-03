package io.deep.chronotrace.autoconfigure;

import io.deep.chronotrace.storage.TimelineStorage;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class ChronoTraceAutoConfigurationTest {
    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ChronoTraceAutoConfiguration.class));

    @Test
    void createsDefaultBeansWhenEnabled() {
        contextRunner.run(context -> assertThat(context).hasSingleBean(TimelineStorage.class));
    }

    @Test
    void backsOffWhenDisabled() {
        contextRunner.withPropertyValues("chronotrace.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(TimelineStorage.class));
    }
}
