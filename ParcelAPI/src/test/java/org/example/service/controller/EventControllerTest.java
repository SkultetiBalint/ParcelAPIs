package org.example.service.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.controller.EventController;
import org.example.models.dto.EventDTOs.EventCreateDTO;
import org.example.models.dto.EventDTOs.EventResponseDTO;
import org.example.security.JwtAuthenticationEntryPoint;
import org.example.security.JwtFilter;
import org.example.service.EventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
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


@WebMvcTest(EventController.class)
@AutoConfigureMockMvc(addFilters = false)
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EventService eventService;

    @MockBean
    private JwtFilter jwtFilter;

    @MockBean
    private JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getAllEvents_ok() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());

        mockMvc.perform(get("/api/events/all"))
                .andExpect(status().isOk());
    }

    @Test
    void getEventById_ok() throws Exception {
        when(eventService.getEventById(1L))
                .thenReturn(EventResponseDTO.builder().id(1L).build());

        mockMvc.perform(get("/api/events/1"))
                .andExpect(status().isOk());
    }

    @Test
    void createEvent_ok() throws Exception {
        EventCreateDTO dto = EventCreateDTO.builder()
                .eventName("Csomag rögzítve")
                .build();

        when(eventService.createEvent(any()))
                .thenReturn(EventResponseDTO.builder().id(1L).build());

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());
    }

    @Test
    void createEvent_validationError() throws Exception {
        // üres eventName — most már @NotBlank-kal védett mező
        EventCreateDTO dto = new EventCreateDTO();

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteEvent_ok() throws Exception {
        doNothing().when(eventService).deleteEvent(1L);

        mockMvc.perform(delete("/api/events/1"))
                .andExpect(status().isOk());
    }
}

