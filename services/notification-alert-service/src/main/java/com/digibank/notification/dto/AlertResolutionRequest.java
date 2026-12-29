package com.digibank.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record AlertResolutionRequest(@NotBlank @Size(max = 1000) String note) { }
