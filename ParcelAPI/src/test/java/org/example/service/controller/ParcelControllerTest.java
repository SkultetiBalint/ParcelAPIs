package org.example.service.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.controller.ParcelController;
import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.enums.ParcelSizeCategoryEnum;
import org.example.security.JwtAuthenticationEntryPoint;
import org.example.security.JwtFilter;
import org.example.service.ParcelService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(ParcelController.class)
@AutoConfigureMockMvc(addFilters = false)
class ParcelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ParcelService parcelService;

    @MockBean
    private JwtFilter jwtFilter;

    @MockBean
    private JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getAllParcels_ok() throws Exception {
        when(parcelService.getAllParcels()).thenReturn(List.of());

        mockMvc.perform(get("/api/parcels/all"))
                .andExpect(status().isOk());
    }

    @Test
    void getParcelById_ok() throws Exception {
        when(parcelService.getParcelById(1L))
                .thenReturn(ParcelResponseDTO.builder().id(1L).build());

        mockMvc.perform(get("/api/parcels/1"))
                .andExpect(status().isOk());
    }

    @Test
    void createParcel_validationError() throws Exception {
        ParcelCreateDTO dto = new ParcelCreateDTO(); // üres

        mockMvc.perform(post("/api/parcels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }


    @Test
    void createParcel_ok() throws Exception {
        ParcelCreateDTO dto = ParcelCreateDTO.builder()
                .parcelNumber("PCL-999")
                .senderEmail("teszt@teszt.hu")
                .receiverEmail("anna@nagy.hu")
                .targetApmId(1L)
                .weight(new BigDecimal("2.50"))
                .sizeCategory(ParcelSizeCategoryEnum.MEDIUM)
                .build();

        when(parcelService.createParcel(any()))
                .thenReturn(ParcelResponseDTO.builder().id(1L).build());

        mockMvc.perform(post("/api/parcels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());
    }

}
