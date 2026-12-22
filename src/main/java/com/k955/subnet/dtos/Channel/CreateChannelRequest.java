package com.k955.subnet.dtos.Channel;

import com.k955.subnet.enums.Channel.Type;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateChannelRequest(
        @NotBlank @Size(max = 225, message = "Channel name cannot exceed 225 characters.") String name,
        @Size(max = 1000, message = "Channel description cannot exceed 1,000 characters.")
        String description,
        @NotNull Type type
) {
}
