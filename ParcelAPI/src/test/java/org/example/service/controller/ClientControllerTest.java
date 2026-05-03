package org.example.service.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.controller.ClientController;
import org.example.models.dto.ClientDTOs.ClientCreateDTO;
import org.example.models.dto.ClientDTOs.ClientResponseDTO;
import org.example.security.JwtAuthenticationEntryPoint;
import org.example.security.JwtFilter;
import org.example.service.ClientService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(ClientController.class)
@AutoConfigureMockMvc(addFilters = false)
class ClientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClientService clientService;

    @MockBean
    private JwtFilter jwtFilter;

    @MockBean
    private JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getAllClients_ok() throws Exception {
        when(clientService.getAllClients()).thenReturn(List.of());

        mockMvc.perform(get("/api/clients/all"))
                .andExpect(status().isOk());
    }

    @Test
    void getClientById_ok() throws Exception {
        when(clientService.getClientById(1L))
                .thenReturn(ClientResponseDTO.builder().id(1L).build());

        mockMvc.perform(get("/api/clients/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createClient_validationError() throws Exception {
        ClientCreateDTO dto = new ClientCreateDTO(); // üres

        mockMvc.perform(post("/api/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createClient_ok() throws Exception {
        ClientCreateDTO dto = new ClientCreateDTO();
        dto.setClientName("Teszteset Kelemen");
        dto.setAddress("Tanyasi utca 1.");
        dto.setZipcode("6000");
        dto.setCity("Barlanglakaly");
        dto.setPhone("06201234567");
        dto.setEmail("test@test.hu");

        when(clientService.createClient(any()))
                .thenReturn(ClientResponseDTO.builder().id(1L).build());

        mockMvc.perform(post("/api/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());
    }

    @Test
    void deleteClient_ok() throws Exception {
        doNothing().when(clientService).deleteClient(1L);

        mockMvc.perform(delete("/api/clients/1"))
                .andExpect(status().isOk());
    }
}
