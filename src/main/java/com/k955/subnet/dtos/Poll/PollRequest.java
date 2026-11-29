package com.k955.subnet.dtos.Poll;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PollRequest(

        @NotBlank
        @Size(max = 500)
        String question,

        Boolean multipleChoice,

        Boolean anonymous,

        @NotEmpty
        @Size(min = 2, max = 10)
        List<@Valid PollOptionRequest> options
) {
}
