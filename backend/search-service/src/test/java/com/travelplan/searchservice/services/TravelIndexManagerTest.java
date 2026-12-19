package com.travelplan.searchservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.travelplan.searchservice.exception.SearchUnavailableException;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.mapping.TypeMapping;
import co.elastic.clients.elasticsearch.indices.CreateIndexResponse;
import co.elastic.clients.elasticsearch.indices.ElasticsearchIndicesClient;
import co.elastic.clients.transport.endpoints.BooleanResponse;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("unchecked")
class TravelIndexManagerTest {

    @Mock
    private ElasticsearchClient client;

    @Mock
    private ElasticsearchIndicesClient indicesClient;

    private TravelIndexManager indexManager;

    @BeforeEach
    void setUp() {
        indexManager = new TravelIndexManager(client);
    }

    @Test
    @DisplayName("travelMapping should map searchable, filterable, date and completion fields")
    void travelMapping_shouldDefineAllFields() {
        // Act
        TypeMapping mapping = TravelIndexManager.travelMapping();

        // Assert
        assertThat(mapping.properties()).containsKeys(
                "id", "title", "description", "countries", "locations", "activities",
                "accommodation", "transportation_details", "price", "start_date", "end_date",
                "manager_id", "status", "media_url", "created_at", "updated_at", "suggest");

        assertThat(mapping.properties().get("title").isSearchAsYouType()).isTrue();
        assertThat(mapping.properties().get("locations").isSearchAsYouType()).isTrue();
        assertThat(mapping.properties().get("countries").text().fields()).containsKey("keyword");
        assertThat(mapping.properties().get("price").isDouble()).isTrue();
        assertThat(mapping.properties().get("start_date").isDate()).isTrue();
        assertThat(mapping.properties().get("suggest").isCompletion()).isTrue();
    }

    @Test
    @DisplayName("ensureIndexExists should create the index only when it is missing")
    void ensureIndexExists_whenMissing_shouldCreateIndex() throws Exception {
        // Arrange
        when(client.indices()).thenReturn(indicesClient);
        BooleanResponse exists = mock(BooleanResponse.class);
        when(exists.value()).thenReturn(false);
        when(indicesClient.exists(any(Function.class))).thenReturn(exists);
        when(indicesClient.create(any(Function.class))).thenReturn(mock(CreateIndexResponse.class));

        // Act
        indexManager.ensureIndexExists();

        // Assert
        verify(indicesClient).create(any(Function.class));
    }

    @Test
    @DisplayName("ensureIndexExists should not recreate an existing index")
    void ensureIndexExists_whenExisting_shouldNotCreateIndex() throws Exception {
        // Arrange
        when(client.indices()).thenReturn(indicesClient);
        BooleanResponse exists = mock(BooleanResponse.class);
        when(exists.value()).thenReturn(true);
        when(indicesClient.exists(any(Function.class))).thenReturn(exists);

        // Act
        indexManager.ensureIndexExists();

        // Assert
        verify(indicesClient, never()).create(any(Function.class));
    }

    @Test
    @DisplayName("ensureIndexExists should check Elasticsearch only once after success")
    void ensureIndexExists_shouldCacheReadiness() throws Exception {
        // Arrange
        when(client.indices()).thenReturn(indicesClient);
        BooleanResponse exists = mock(BooleanResponse.class);
        when(exists.value()).thenReturn(true);
        when(indicesClient.exists(any(Function.class))).thenReturn(exists);

        // Act
        indexManager.ensureIndexExists();
        indexManager.ensureIndexExists();

        // Assert
        verify(indicesClient, times(1)).exists(any(Function.class));
    }

    @Test
    @DisplayName("ensureIndexExists should throw SearchUnavailableException when Elasticsearch is down")
    void ensureIndexExists_whenElasticsearchIsDown_shouldThrow() throws Exception {
        // Arrange
        when(client.indices()).thenReturn(indicesClient);
        when(indicesClient.exists(any(Function.class))).thenThrow(new IOException("connection refused"));

        // Act + Assert
        assertThatThrownBy(() -> indexManager.ensureIndexExists())
                .isInstanceOf(SearchUnavailableException.class);
    }

}
