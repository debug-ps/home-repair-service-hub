package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CustomerProfileReplaceRequest(
        @NotBlank(message = "Name must not be blank")
        @Size(max = 120, message = "Name must be at most 120 characters")
        String name,

        @NotBlank(message = "Email must not be blank")
        @Email(message = "Email must be a valid email address")
        @Size(max = 254, message = "Email must be at most 254 characters")
        String email,

        @NotBlank(message = "Description must not be blank")
        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        List<@NotBlank(message = "Tags must not contain blank values")
                @Size(max = 60, message = "Each tag must be at most 60 characters") String> tags
) {
}
