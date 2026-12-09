package com.k955.subnet.dtos.Board;

import jakarta.validation.constraints.Size;

public record UpdateBoardRequest(
        @Size(min = 2, max = 120)
        String name,

        @Size(max = 1000)
        String description
) {
}
