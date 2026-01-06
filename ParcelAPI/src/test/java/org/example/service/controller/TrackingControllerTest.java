package org.example.service.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.controller.TrackingController;
import org.example.models.dto.TrackingDTOs.TrackingCreateDTO;
import org.example.models.dto.TrackingDTOs.TrackingResponseDTO;
import org.example.service.TrackingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(TrackingController.class)
class TrackingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TrackingService trackingService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getAllTrackings_ok() throws Exception {
        when(trackingService.getAllTrackings()).thenReturn(List.of());

        mockMvc.perform(get("/api/trackings/all"))
                .andExpect(status().isOk());
    }


    @Test
    void getTrackingById_ok() throws Exception {
        when(trackingService.getTrackingById(1L))
                .thenReturn(TrackingResponseDTO.builder().id(1L).build());

        mockMvc.perform(get("/api/trackings/1"))
                .andExpect(status().isOk());
    }


    @Test
    void createTracking_ok() throws Exception {

        TrackingCreateDTO dto = new TrackingCreateDTO();
        dto.setParcelId(1L);
        dto.setEventId(1L);

        when(trackingService.createTracking(any()))
                .thenReturn(TrackingResponseDTO.builder().id(1L).build());

        mockMvc.perform(post("/api/trackings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());
    }


}
