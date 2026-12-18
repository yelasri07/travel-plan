package com.travelplan.searchservice.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.travelplan.searchservice.exception.SearchUnavailableException;
import com.travelplan.searchservice.services.TravelIndexManager;

class StartupIndexInitializerTest {

    @Test
    @DisplayName("run should prepare the index at startup")
    void run_shouldEnsureIndexExists() {
        // Arrange
        TravelIndexManager indexManager = mock(TravelIndexManager.class);
        StartupIndexInitializer initializer = new StartupIndexInitializer(indexManager);

        // Act
        initializer.run(null);

        // Assert
        verify(indexManager).ensureIndexExists();
    }

    @Test
    @DisplayName("run should not stop the service when Elasticsearch is down")
    void run_whenElasticsearchIsDown_shouldNotThrow() {
        // Arrange
        TravelIndexManager indexManager = mock(TravelIndexManager.class);
        doThrow(new SearchUnavailableException("down", new RuntimeException("connection refused")))
                .when(indexManager).ensureIndexExists();
        StartupIndexInitializer initializer = new StartupIndexInitializer(indexManager);

        // Act + Assert
        assertThatCode(() -> initializer.run(null)).doesNotThrowAnyException();
    }

}
