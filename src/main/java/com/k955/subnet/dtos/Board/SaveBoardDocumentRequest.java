package com.k955.subnet.dtos.Board;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;

public record SaveBoardDocumentRequest(
        @NotNull
        Long baseRevision,

        @NotNull
        JsonNode elements,

        @NotNull
        JsonNode appState
) {
}
