package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RepairRequestReplaceRequest(
        @NotBlank(message = "Title must not be blank")
        @Size(max = 150, message = "Title must be at most 150 characters")
        String title,

        @NotBlank(message = "Description must not be blank")
        @Size(max = 2000, message = "Description must be at most 2000 characters")
        String description,

        List<@NotBlank(message = "Tags must not contain blank values")
                @Size(max = 60, message = "Each tag must be at most 60 characters") String> tags,

        @NotNull(message = "Customer ID is required")
        @Positive(message = "Customer ID must be a positive number")
        Long customerId
) {
}
