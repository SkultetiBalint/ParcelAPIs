package org.example.models.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginDTO {

    @NotBlank(message = "A felhasználónév nem lehet üres")
    @Size(max = 64, message = "A felhasználónév legfeljebb 64 karakter lehet")
    private String username;

    @NotBlank(message = "A jelszó nem lehet üres")
    @Size(max = 128, message = "A jelszó legfeljebb 128 karakter lehet")
    private String password;
}
