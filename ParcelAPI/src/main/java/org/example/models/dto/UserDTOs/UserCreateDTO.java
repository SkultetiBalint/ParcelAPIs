package org.example.models.dto.UserDTOs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.models.enums.UserRoleEnum;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCreateDTO {

    @NotBlank(message = "A felhasználónév kötelező")
    @Pattern(regexp = "^[a-z0-9._-]{3,64}$",
            message = "A felhasználónév 3-64 karakter: kisbetű, szám, pont, kötőjel, aláhúzás")
    private String username;

    @NotBlank(message = "A jelszó kötelező")
    @Size(min = 8, max = 128, message = "A jelszó 8-128 karakter között lehet")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9]).*$",
            message = "A jelszónak betűt és számot is kell tartalmaznia")
    private String password;

    @NotNull(message = "A szerepkör kötelező")
    private UserRoleEnum role;

    /** CLIENT szerepkörnél kötelező, más szerepkörnél tilos. */
    @Positive(message = "Érvénytelen ügyfél azonosító")
    private Long clientId;
}
