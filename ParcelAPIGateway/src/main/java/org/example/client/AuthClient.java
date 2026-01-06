package org.example.client;

import org.example.dto.LoginDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "auth-client",
        url = "${data.service.base-url}"
)
public interface AuthClient {

    @PostMapping("/auth/login")
    String login(@RequestBody LoginDTO dto);
}
