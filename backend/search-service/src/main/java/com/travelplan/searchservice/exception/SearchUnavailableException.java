package com.travelplan.searchservice.exception;

// thrown when Elasticsearch cannot be reached or answers with an error
public class SearchUnavailableException extends RuntimeException {

    public SearchUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

}
