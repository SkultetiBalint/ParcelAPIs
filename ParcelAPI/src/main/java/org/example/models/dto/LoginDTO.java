package org.example.models.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginDTO {

    @NotBlank(message = "A felhasználónév nem lehet üres")
    @Size(min = 3, max = 64, message = "A felhasználónév 3-64 karakter között lehet")
    private String username;

    @NotBlank(message = "A jelszó nem lehet üres")
    @Size(min = 4, max = 128, message = "A jelszó 4-128 karakter között lehet")
    private String password;
}
