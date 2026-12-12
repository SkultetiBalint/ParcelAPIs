package org.example.service;

import org.example.exception.BadRequestException;
import org.example.exception.ConflictException;
import org.example.exception.NotFoundException;
import org.example.models.dto.ApmDTOs.ApmCreateDTO;
import org.example.models.dto.ApmDTOs.ApmResponseDTO;
import org.example.models.entity.Apm;
import org.example.models.enums.AuditActionEnum;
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
import static org.example.support.TestFixtures.admin;
import static org.example.support.TestFixtures.apm;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApmServiceTest {

    @Mock private ApmRepository apmRepository;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private ApmService apmService;

    private static ApmCreateDTO createDto() {
        return ApmCreateDTO.builder()
                .apmCode("APM-NEW01")
                .name("Új automata")
                .address("Teszt utca 1.")
                .zipcode("1011")
                .city("Budapest")
                .capacity(12)
                .build();
    }

    @Test
    void getAllApms_mapsEveryField() {
        when(apmRepository.findAllByOrderByApmCodeAsc()).thenReturn(List.of(apm(1L, 10, 4)));

        List<ApmResponseDTO> result = apmService.getAllApms();

        assertThat(result).singleElement().satisfies(dto -> {
            assertThat(dto.getApmCode()).isEqualTo("APM-T1");
            assertThat(dto.getCapacity()).isEqualTo(10);
            assertThat(dto.getCurrentLoad()).isEqualTo(4);
            assertThat(dto.isActive()).isTrue();
        });
    }

    @Test
    void createApm_startsEmptyAndActive_andIsAudited() {
        when(apmRepository.existsByApmCode("APM-NEW01")).thenReturn(false);
        when(apmRepository.save(any(Apm.class))).thenAnswer(inv -> {
            Apm saved = inv.getArgument(0);
            saved.setId(9L);
            return saved;
        });

        ApmResponseDTO dto = apmService.createApm(createDto(), admin());

        assertThat(dto.getId()).isEqualTo(9L);
        assertThat(dto.getCurrentLoad()).isZero();
        assertThat(dto.isActive()).isTrue();
        verify(auditLogService).log(eq(AuditLogService.ENTITY_APM), eq(9L), eq(AuditActionEnum.CREATE), eq("admin"),
                anyString());
    }

    @Test
    void createApm_duplicateCodeIsConflict() {
        when(apmRepository.existsByApmCode("APM-NEW01")).thenReturn(true);

        assertThatThrownBy(() -> apmService.createApm(createDto(), admin())).isInstanceOf(ConflictException.class);
        verify(apmRepository, never()).save(any());
    }

    @Test
    void deactivate_emptyApm() {
        Apm apm = apm(1L, 10, 0);
        when(apmRepository.findById(1L)).thenReturn(Optional.of(apm));

        assertThat(apmService.setActive(1L, false, admin()).isActive()).isFalse();
        verify(auditLogService).log(eq(AuditLogService.ENTITY_APM), eq(1L), eq(AuditActionEnum.DEACTIVATE),
                eq("admin"), anyString());
    }

    @Test
    void deactivate_apmWithParcelsIsRejected() {
        Apm apm = apm(1L, 10, 2);
        when(apmRepository.findById(1L)).thenReturn(Optional.of(apm));

        assertThatThrownBy(() -> apmService.setActive(1L, false, admin())).isInstanceOf(BadRequestException.class);
        assertThat(apm.isActive()).isTrue();
    }

    @Test
    void setActive_sameStateIsNoOp() {
        when(apmRepository.findById(1L)).thenReturn(Optional.of(apm(1L, 10, 0)));

        assertThat(apmService.setActive(1L, true, admin()).isActive()).isTrue();
        verifyNoInteractions(auditLogService);
    }

    @Test
    void setActive_unknownApm() {
        when(apmRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> apmService.setActive(99L, true, admin())).isInstanceOf(NotFoundException.class);
    }
}
