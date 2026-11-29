package com.k955.subnet.dtos.Poll;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePollRequest(

        @NotBlank
        @Size(max = 500)
        String question

) {
}
