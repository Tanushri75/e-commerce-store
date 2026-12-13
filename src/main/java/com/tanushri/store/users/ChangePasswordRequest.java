package com.tanushri.store.users;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChangePasswordRequest {
    @NotNull(message = "old password is required")
    private String oldPassword;
    @NotNull(message = "new password is required")
    @Size(min = 6, max = 25, message = "Password must be between 6 and 25 characters long")
    private String newPassword;
}
