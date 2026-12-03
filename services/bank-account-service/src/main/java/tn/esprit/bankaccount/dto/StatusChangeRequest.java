package tn.esprit.bankaccount.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StatusChangeRequest(@NotBlank @Size(max = 255) String reason) {
}
