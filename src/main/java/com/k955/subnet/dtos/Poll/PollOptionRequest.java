package com.k955.subnet.dtos.Poll;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PollOptionRequest(
        @NotBlank @Size(max = 150) String optionText
) {
}
