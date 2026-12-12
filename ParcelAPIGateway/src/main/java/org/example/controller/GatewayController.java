package org.example.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.example.service.DataService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * Az egyetlen gateway végpont: minden {@code /gateway-api/v1/**} kérést továbbít.
 * Az API leírása a ParcelAPI Swagger felületén található (docs/03_design/api.md).
 */
@RestController
@RequiredArgsConstructor
public class GatewayController {

    private final DataService dataService;

    @RequestMapping(value = DataService.GATEWAY_PREFIX + "/**",
            method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH,
                    RequestMethod.DELETE})
    public ResponseEntity<byte[]> forward(HttpServletRequest request) throws IOException {
        return dataService.forward(request);
    }
}
