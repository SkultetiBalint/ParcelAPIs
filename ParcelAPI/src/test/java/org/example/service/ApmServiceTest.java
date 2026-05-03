package org.example.service;

import org.example.exception.BadRequestException;
import org.example.models.dto.ApmDTOs.ApmCreateDTO;
import org.example.models.dto.ApmDTOs.ApmResponseDTO;
import org.example.models.entity.Apm;
import org.example.models.repository.ApmRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApmServiceTest {

    @Mock private ApmRepository apmRepository;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private ApmService apmService;

    @Test
    void getAllApms_returnsMappedList() {
        Apm apm = new Apm();
        apm.setId(1L);
        apm.setApmCode("APM-X1");
        apm.setName("Test");
        apm.setCity("Budapest");
        apm.setCapacity(20);
        apm.setCurrentLoad(5);
        apm.setActive(true);

        when(apmRepository.findAll()).thenReturn(List.of(apm));

        List<ApmResponseDTO> result = apmService.getAllApms();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getApmCode()).isEqualTo("APM-X1");
        assertThat(result.get(0).getCurrentLoad()).isEqualTo(5);
    }

    @Test
    void createApm_success() {
        ApmCreateDTO dto = ApmCreateDTO.builder()
                .apmCode("APM-NEW")
                .name("Új automata")
                .address("Fő utca 1")
                .zipcode("1011")
                .city("Budapest")
                .capacity(30)
                .build();

        when(apmRepository.findByApmCode("APM-NEW")).thenReturn(Optional.empty());
        when(apmRepository.save(any(Apm.class))).thenAnswer(inv -> {
            Apm saved = inv.getArgument(0);
            saved.setId(99L);
            return saved;
        });

        ApmResponseDTO result = apmService.createApm(dto, "admin");

        assertThat(result.getApmCode()).isEqualTo("APM-NEW");
        assertThat(result.getCurrentLoad()).isEqualTo(0);
        assertThat(result.isActive()).isTrue();
        verify(auditLogService).log(eq("APM"), eq(99L), any(), eq("admin"), anyString());
    }

    @Test
    void createApm_duplicateCode_throws() {
        ApmCreateDTO dto = ApmCreateDTO.builder()
                .apmCode("APM-DUP")
                .name("X").address("Y").city("Z").capacity(10).build();

        when(apmRepository.findByApmCode("APM-DUP")).thenReturn(Optional.of(new Apm()));

        assertThatThrownBy(() -> apmService.createApm(dto, "admin"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already exists");

        verify(apmRepository, never()).save(any());
    }
}
