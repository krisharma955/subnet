package com.k955.subnet.dtos.Board;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AttachBoardRequest(
        @NotNull
        UUID boardId
) {
}
