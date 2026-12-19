package com.travelplan.searchservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.travelplan.searchservice.dto.EventDTO.TravelEvent;
import com.travelplan.searchservice.dto.PageResponse;
import com.travelplan.searchservice.dto.SearchDTO.SearchTravel;
import com.travelplan.searchservice.exception.SearchUnavailableException;
import com.travelplan.searchservice.mapper.SearchMapper;
import com.travelplan.searchservice.models.TravelDocument;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch.core.DeleteRequest;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.CompletionSuggest;
import co.elastic.clients.elasticsearch.core.search.CompletionSuggestOption;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.HitsMetadata;
import co.elastic.clients.elasticsearch.core.search.Suggestion;
import co.elastic.clients.elasticsearch.core.search.TotalHits;
import co.elastic.clients.elasticsearch.core.search.TotalHitsRelation;
import co.elastic.clients.util.ObjectBuilder;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({ "unchecked", "rawtypes" })
class SearchServiceTest {

    @Mock
    private ElasticsearchClient client;

    @Mock
    private TravelIndexManager indexManager;

    @InjectMocks
    private SearchService searchService;

    private final Instant start = Instant.parse("2027-06-01T10:00:00Z");
    private final Instant end = Instant.parse("2027-06-10T10:00:00Z");

    private TravelEvent event() {
        return new TravelEvent("travel-1", "Japan trip", "Temples and sushi", new BigDecimal("1500.00"),
                start, end, "manager-1", List.of("Japan"), List.of("https://img/1.jpg"),
                List.of("Tokyo", "Kyoto"), List.of("Ryokan"), List.of("Tea ceremony"),
                "Shinkansen", start.minusSeconds(3600), start.minusSeconds(60));
    }

    @Test
    @DisplayName("indexTravel should upsert the document with the travel id as document id")
    void indexTravel_shouldIndexDocumentById() throws Exception {
        // Arrange
        when(client.index(any(Function.class))).thenAnswer(invocation -> {
            Function<IndexRequest.Builder<TravelDocument>, ObjectBuilder<IndexRequest<TravelDocument>>> builderFn = invocation
                    .getArgument(0);
            IndexRequest<TravelDocument> request = builderFn.apply(new IndexRequest.Builder<>()).build();

            // Assert
            assertThat(request.index()).isEqualTo("travels");
            assertThat(request.id()).isEqualTo("travel-1");
            assertThat(request.document().title()).isEqualTo("Japan trip");
            assertThat(request.document().suggest()).isNotEmpty();
            return null;
        });

        // Act
        searchService.indexTravel(event());

        // Assert
        verify(indexManager).ensureIndexExists();
        verify(client).index(any(Function.class));
    }

    @Test
    @DisplayName("indexTravel should ignore events without an id")
    void indexTravel_withoutId_shouldBeIgnored() throws Exception {
        // Arrange
        TravelEvent event = new TravelEvent(" ", "No id", null, null, null, null, null,
                null, null, null, null, null, null, null, null);

        // Act
        searchService.indexTravel(event);

        // Assert
        verifyNoInteractions(indexManager, client);
    }

    @Test
    @DisplayName("indexTravel should throw SearchUnavailableException when Elasticsearch is down")
    void indexTravel_whenElasticsearchIsDown_shouldThrow() throws Exception {
        // Arrange
        when(client.index(any(Function.class))).thenThrow(new IOException("connection refused"));

        // Act + Assert
        assertThatThrownBy(() -> searchService.indexTravel(event()))
                .isInstanceOf(SearchUnavailableException.class);
    }

    @Test
    @DisplayName("deleteTravel should delete the document by travel id")
    void deleteTravel_shouldDeleteById() throws Exception {
        // Arrange
        when(client.delete(any(Function.class))).thenAnswer(invocation -> {
            Function<DeleteRequest.Builder, ObjectBuilder<DeleteRequest>> builderFn = invocation.getArgument(0);
            DeleteRequest request = builderFn.apply(new DeleteRequest.Builder()).build();

            // Assert
            assertThat(request.index()).isEqualTo("travels");
            assertThat(request.id()).isEqualTo("travel-1");
            return null;
        });

        // Act
        searchService.deleteTravel("travel-1");

        // Assert
        verify(indexManager).ensureIndexExists();
        verify(client).delete(any(Function.class));
    }

    @Test
    @DisplayName("deleteTravel should not fail when the document is already gone")
    void deleteTravel_whenDocumentNotFound_shouldIgnore() throws Exception {
        // Arrange
        ElasticsearchException notFound = mock(ElasticsearchException.class);
        when(notFound.status()).thenReturn(404);
        when(client.delete(any(Function.class))).thenThrow(notFound);

        // Act
        searchService.deleteTravel("travel-1");

        // Assert
        verify(client).delete(any(Function.class));
    }

    @Test
    @DisplayName("deleteTravel should throw SearchUnavailableException when Elasticsearch is down")
    void deleteTravel_whenElasticsearchIsDown_shouldThrow() throws Exception {
        // Arrange
        when(client.delete(any(Function.class))).thenThrow(new IOException("connection refused"));

        // Act + Assert
        assertThatThrownBy(() -> searchService.deleteTravel("travel-1"))
                .isInstanceOf(SearchUnavailableException.class);
    }

    @Test
    @DisplayName("search should send text query and filters, then map the hits")
    void search_shouldBuildQueryAndReturnPage() throws Exception {
        // Arrange
        TravelDocument doc = SearchMapper.fromEvent(event());
        Hit<TravelDocument> hit = Hit.of(h -> h.index("travels").id("travel-1").source(doc));
        SearchResponse<TravelDocument> response = mock(SearchResponse.class);
        HitsMetadata<TravelDocument> hits = mock(HitsMetadata.class);
        when(response.hits()).thenReturn(hits);
        when(hits.hits()).thenReturn(List.of(hit));
        when(hits.total()).thenReturn(TotalHits.of(t -> t.value(11).relation(TotalHitsRelation.Eq)));
        when(client.search(any(SearchRequest.class), eq(TravelDocument.class))).thenReturn(response);

        // Act
        PageResponse<SearchTravel> page = searchService.search("japan", "Japan",
                new BigDecimal("100"), new BigDecimal("2000"), start, end, 1, 5);

        // Assert
        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(client).search(captor.capture(), eq(TravelDocument.class));
        SearchRequest request = captor.getValue();

        assertThat(request.index()).containsExactly("travels");
        assertThat(request.from()).isEqualTo(5);
        assertThat(request.size()).isEqualTo(5);
        assertThat(request.query().bool().must()).hasSize(1);
        assertThat(request.query().bool().filter()).hasSize(3);
        assertThat(request.sort()).hasSize(2);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).id()).isEqualTo("travel-1");
        assertThat(page.content().get(0).title()).isEqualTo("Japan trip");
        assertThat(page.content().get(0).countries()).containsExactly("Japan");
        assertThat(page.totalElements()).isEqualTo(11);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.number()).isEqualTo(1);
        assertThat(page.numberOfElements()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(5);
        assertThat(page.first()).isFalse();
        assertThat(page.last()).isFalse();
        assertThat(page.empty()).isFalse();
    }

    @Test
    @DisplayName("search without text should match all travels and sort by start date")
    void search_withoutText_shouldMatchAll() throws Exception {
        // Arrange
        SearchResponse<TravelDocument> response = mock(SearchResponse.class);
        HitsMetadata<TravelDocument> hits = mock(HitsMetadata.class);
        when(response.hits()).thenReturn(hits);
        when(hits.hits()).thenReturn(List.of());
        when(hits.total()).thenReturn(TotalHits.of(t -> t.value(0).relation(TotalHitsRelation.Eq)));
        when(client.search(any(SearchRequest.class), eq(TravelDocument.class))).thenReturn(response);

        // Act
        PageResponse<SearchTravel> page = searchService.search(" ", null, null, null, null, null, -1, 0);

        // Assert
        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(client).search(captor.capture(), eq(TravelDocument.class));
        SearchRequest request = captor.getValue();

        assertThat(request.from()).isZero();
        assertThat(request.size()).isEqualTo(8);
        assertThat(request.query().bool().must().get(0).isMatchAll()).isTrue();
        assertThat(request.query().bool().filter()).isEmpty();
        assertThat(request.sort()).hasSize(1);

        assertThat(page.content()).isEmpty();
        assertThat(page.empty()).isTrue();
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isTrue();
        assertThat(page.totalPages()).isZero();
    }

    @Test
    @DisplayName("search should throw SearchUnavailableException when Elasticsearch is down")
    void search_whenElasticsearchIsDown_shouldThrow() throws Exception {
        // Arrange
        when(client.search(any(SearchRequest.class), eq(TravelDocument.class)))
                .thenThrow(new IOException("connection refused"));

        // Act + Assert
        assertThatThrownBy(() -> searchService.search("japan", null, null, null, null, null, 0, 8))
                .isInstanceOf(SearchUnavailableException.class);
    }

    @Test
    @DisplayName("autocomplete should query the completion field and return unique suggestions")
    void autocomplete_shouldReturnSuggestions() throws Exception {
        // Arrange
        SearchResponse<TravelDocument> response = mock(SearchResponse.class);
        CompletionSuggestOption<TravelDocument> option = mock(CompletionSuggestOption.class);
        when(option.text()).thenReturn("Japan trip");
        CompletionSuggest<TravelDocument> completion = mock(CompletionSuggest.class);
        when(completion.options()).thenReturn(List.of(option, option));
        Suggestion<TravelDocument> suggestion = mock(Suggestion.class);
        when(suggestion.isCompletion()).thenReturn(true);
        when(suggestion.completion()).thenReturn(completion);
        when(response.suggest()).thenReturn(Map.of("travel-suggestions", List.of(suggestion)));

        when(client.search(any(Function.class), eq(TravelDocument.class))).thenAnswer(invocation -> {
            Function<SearchRequest.Builder, ObjectBuilder<SearchRequest>> builderFn = invocation.getArgument(0);
            SearchRequest request = builderFn.apply(new SearchRequest.Builder()).build();

            // Assert
            assertThat(request.index()).containsExactly("travels");
            assertThat(request.size()).isZero();
            assertThat(request.suggest().suggesters().get("travel-suggestions").prefix()).isEqualTo("jap");
            assertThat(request.suggest().suggesters().get("travel-suggestions").completion().field()).isEqualTo("suggest");
            return response;
        });

        // Act
        List<String> suggestions = searchService.autocomplete("jap", 5);

        // Assert
        assertThat(suggestions).containsExactly("Japan trip");
    }

    @Test
    @DisplayName("autocomplete should return an empty list for a blank prefix without calling Elasticsearch")
    void autocomplete_withBlankPrefix_shouldReturnEmpty() {
        // Act
        List<String> suggestions = searchService.autocomplete("  ", 5);

        // Assert
        assertThat(suggestions).isEmpty();
        verifyNoInteractions(indexManager, client);
    }

    @Test
    @DisplayName("autocomplete should throw SearchUnavailableException when Elasticsearch is down")
    void autocomplete_whenElasticsearchIsDown_shouldThrow() throws Exception {
        // Arrange
        when(client.search(any(Function.class), eq(TravelDocument.class)))
                .thenThrow(new IOException("connection refused"));

        // Act + Assert
        assertThatThrownBy(() -> searchService.autocomplete("jap", 5))
                .isInstanceOf(SearchUnavailableException.class);
    }

}
