package com.chp.chpers.service;

import com.chp.chpers.common.constant.CertificateTypeEnum;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CertificateStandardDTO;
import com.chp.chpers.entity.CertificateStandardEntity;
import com.chp.chpers.entity.SkillEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CertificateStandardRepository;
import com.chp.chpers.repository.SkillRepository;
import com.chp.chpers.service.impl.CertificateStandardServiceImpl;
import com.chp.chpers.util.CommonUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Kiểm thử cho CertificateStandardServiceImpl")
class CertificateStandardServiceImplTest {

    @InjectMocks
    private CertificateStandardServiceImpl certificateStandardService;

    @Mock
    private CertificateStandardRepository standardRepository;
    @Mock
    private SkillRepository skillRepository;

    private CertificateStandardEntity standard;
    private SkillEntity skill1;
    private SkillEntity skill2;

    @BeforeEach
    void setup() {
        skill1 = SkillEntity.builder().id(10).name("Java").build();
        skill2 = SkillEntity.builder().id(20).name("Spring Boot").build();

        standard = CertificateStandardEntity.builder()
                .id(1)
                .name("Oracle Certified Professional")
                .description("A standard for Java developers.")
                .issuingOrganization("Oracle")
                .type(CertificateTypeEnum.OTHER)
                .isDeleted(false)
                .version(1)
                .validatedSkills(new HashSet<>())
                .build();
    }

    @Nested
    @DisplayName("Phương thức createStandard")
    class CreateStandardTests {

        @Test
        @DisplayName("Thành công khi tạo chuẩn mới không có kỹ năng")
        void createStandard_Success_WithoutSkills() {
            // Arrange
            CertificateStandardDTO.CreateStandardRequest request = new CertificateStandardDTO.CreateStandardRequest(
                    "New Standard", "Desc", "Org", CertificateTypeEnum.OTHER, null
            );
            when(standardRepository.findByNameIgnoreCaseAndIsDeletedFalse(request.name())).thenReturn(Optional.empty());
            when(standardRepository.save(any(CertificateStandardEntity.class))).thenReturn(standard);

            // Act
            CertificateStandardDTO.StandardDetail result = certificateStandardService.createStandard(request);

            // Assert
            assertNotNull(result);
            assertEquals(standard.getId(), result.getId());
            verify(skillRepository, never()).findByIdInAndIsDeletedFalse(any());
        }

        @Test
        @DisplayName("Thành công khi tạo chuẩn mới với các kỹ năng hợp lệ")
        void createStandard_Success_WithValidSkills() {
            // Arrange
            Set<Integer> skillIds = Set.of(10, 20);
            CertificateStandardDTO.CreateStandardRequest request = new CertificateStandardDTO.CreateStandardRequest(
                    "New Standard", "Desc", "Org", CertificateTypeEnum.OTHER, skillIds
            );
            when(standardRepository.findByNameIgnoreCaseAndIsDeletedFalse(request.name())).thenReturn(Optional.empty());
            when(skillRepository.findByIdInAndIsDeletedFalse(skillIds)).thenReturn(List.of(skill1, skill2));
            when(standardRepository.save(any(CertificateStandardEntity.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            certificateStandardService.createStandard(request);

            // Assert
            ArgumentCaptor<CertificateStandardEntity> captor = ArgumentCaptor.forClass(CertificateStandardEntity.class);
            verify(standardRepository).save(captor.capture());
            assertEquals(2, captor.getValue().getValidatedSkills().size());
        }

        @Test
        @DisplayName("Thất bại khi tên chuẩn đã tồn tại")
        void createStandard_ThrowsException_WhenNameIsDuplicate() {
            CertificateStandardDTO.CreateStandardRequest request = new CertificateStandardDTO.CreateStandardRequest(
                    standard.getName(), "Desc", "Org", CertificateTypeEnum.OTHER, null
            );
            when(standardRepository.findByNameIgnoreCaseAndIsDeletedFalse(request.name())).thenReturn(Optional.of(standard));

            APIException ex = assertThrows(APIException.class, () -> certificateStandardService.createStandard(request));
            assertEquals(ErrorEnum.DUPLICATE_ENTRY.getCode(), ex.getErrorCode());
        }

        @Test
        @DisplayName("Thất bại khi một trong các Skill ID không hợp lệ")
        void createStandard_ThrowsException_WhenSkillIdIsInvalid() {
            Set<Integer> skillIds = Set.of(10, 999); // Skill 999 không tồn tại
            CertificateStandardDTO.CreateStandardRequest request = new CertificateStandardDTO.CreateStandardRequest(
                    "New Standard", "Desc", "Org", CertificateTypeEnum.OTHER, skillIds
            );
            when(standardRepository.findByNameIgnoreCaseAndIsDeletedFalse(request.name())).thenReturn(Optional.empty());
            when(skillRepository.findByIdInAndIsDeletedFalse(skillIds)).thenReturn(List.of(skill1)); // Chỉ trả về 1 skill

            APIException ex = assertThrows(APIException.class, () -> certificateStandardService.createStandard(request));
            assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
        }
    }

    @Nested
    @DisplayName("Phương thức updateStandard")
    class UpdateStandardTests {

        private CertificateStandardDTO.UpdateStandardRequest updateRequest;

        @BeforeEach
        void setupRequest() {
            updateRequest = new CertificateStandardDTO.UpdateStandardRequest(
                    "Updated Name", "Updated Desc", "Updated Org", CertificateTypeEnum.BACHELORS, Set.of(10)
            );
        }

        @Test
        @DisplayName("Thành công khi cập nhật chuẩn")
        void updateStandard_Success() {
            // Arrange
            when(standardRepository.findByIdAndIsDeletedFalse(standard.getId())).thenReturn(Optional.of(standard));
            when(skillRepository.findByIdInAndIsDeletedFalse(Set.of(10))).thenReturn(List.of(skill1));
            when(standardRepository.save(any(CertificateStandardEntity.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            certificateStandardService.updateStandard(standard.getId(), updateRequest);

            // Assert
            ArgumentCaptor<CertificateStandardEntity> captor = ArgumentCaptor.forClass(CertificateStandardEntity.class);
            verify(standardRepository).save(captor.capture());
            CertificateStandardEntity updated = captor.getValue();

            assertEquals("Updated Name", updated.getName());
            assertEquals(1, updated.getValidatedSkills().size());
            assertTrue(updated.getValidatedSkills().contains(skill1));
        }

        @Test
        @DisplayName("Thành công khi xóa tất cả kỹ năng")
        void updateStandard_Success_WhenClearingSkills() {
            // Arrange
            standard.getValidatedSkills().add(skill1); // Giả lập đã có skill
            CertificateStandardDTO.UpdateStandardRequest requestWithoutSkills = new CertificateStandardDTO.UpdateStandardRequest(
                    "Updated Name", "Desc", "Org", CertificateTypeEnum.OTHER, Collections.emptySet()
            );
            when(standardRepository.findByIdAndIsDeletedFalse(standard.getId())).thenReturn(Optional.of(standard));
            when(standardRepository.save(any(CertificateStandardEntity.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            certificateStandardService.updateStandard(standard.getId(), requestWithoutSkills);

            // Assert
            ArgumentCaptor<CertificateStandardEntity> captor = ArgumentCaptor.forClass(CertificateStandardEntity.class);
            verify(standardRepository).save(captor.capture());
            assertTrue(captor.getValue().getValidatedSkills().isEmpty());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy chuẩn")
        void updateStandard_ThrowsException_WhenNotFound() {
            when(standardRepository.findByIdAndIsDeletedFalse(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> certificateStandardService.updateStandard(999, updateRequest));
        }

        @Test
        @DisplayName("Thất bại khi đổi sang tên đã tồn tại")
        void updateStandard_ThrowsException_WhenNewNameIsDuplicate() {
            CertificateStandardEntity anotherStandard = CertificateStandardEntity.builder().id(2).name("Existing Name").build();
            when(standardRepository.findByIdAndIsDeletedFalse(standard.getId())).thenReturn(Optional.of(standard));
            when(standardRepository.findByNameIgnoreCaseAndIsDeletedFalse("Existing Name")).thenReturn(Optional.of(anotherStandard));

            CertificateStandardDTO.UpdateStandardRequest reqWithDuplicateName = new CertificateStandardDTO.UpdateStandardRequest(
                    "Existing Name", "Desc", "Org", CertificateTypeEnum.OTHER, null
            );

            assertThrows(APIException.class, () -> certificateStandardService.updateStandard(standard.getId(), reqWithDuplicateName));
        }
    }

    @Nested
    @DisplayName("Phương thức deleteStandard")
    class DeleteStandardTests {

        @Test
        @DisplayName("Thành công khi xóa mềm chuẩn")
        void deleteStandard_Success() {
            // Arrange
            when(standardRepository.findByIdAndIsDeletedFalse(standard.getId())).thenReturn(Optional.of(standard));

            // Act
            certificateStandardService.deleteStandard(standard.getId());

            // Assert
            ArgumentCaptor<CertificateStandardEntity> captor = ArgumentCaptor.forClass(CertificateStandardEntity.class);
            verify(standardRepository).save(captor.capture());
            assertTrue(captor.getValue().getIsDeleted());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy chuẩn")
        void deleteStandard_ThrowsException_WhenNotFound() {
            when(standardRepository.findByIdAndIsDeletedFalse(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> certificateStandardService.deleteStandard(999));
        }
    }

    @Nested
    @DisplayName("Các phương thức lấy danh sách và chi tiết")
    class GettersTests {

        @Test
        @DisplayName("getStandardDetail - Thành công")
        void getStandardDetail_Success() {
            // Arrange
            standard.getValidatedSkills().add(skill1);
            when(standardRepository.findByIdWithSkillsAndIsDeletedFalse(standard.getId())).thenReturn(Optional.of(standard));

            // Act
            CertificateStandardDTO.StandardDetail detail = certificateStandardService.getStandardDetail(standard.getId());

            // Assert
            assertNotNull(detail);
            assertEquals(standard.getName(), detail.getName());
            assertEquals(1, detail.getValidatedSkills().size());
            assertEquals(skill1.getName(), detail.getValidatedSkills().iterator().next().getName());
        }

        @Test
        @DisplayName("getAllStandards - Trả về danh sách")
        void getAllStandards_Success() {
            when(standardRepository.findByIsDeletedFalse()).thenReturn(List.of(standard));
            List<CertificateStandardDTO.StandardListItem> result = certificateStandardService.getAllStandards();
            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("listStandards - Thành công khi có tìm kiếm")
        void listStandards_Success_WithSearchTerm() {
            Page<CertificateStandardEntity> page = new PageImpl<>(List.of(standard));
            when(standardRepository.searchAndIsDeletedFalse(eq("oracle"), any(Pageable.class))).thenReturn(page);

            PaginatedResponse<CertificateStandardDTO.StandardListItem> response = certificateStandardService.listStandards("oracle", 0, 10, "name", "asc");

            assertEquals(1, response.getData().size());
            verify(standardRepository, times(1)).searchAndIsDeletedFalse(anyString(), any());
            verify(standardRepository, never()).findByIsDeletedFalse(any(Pageable.class));
        }

        @Test
        @DisplayName("listStandards - Thành công khi không có tìm kiếm")
        void listStandards_Success_WithoutSearchTerm() {
            Page<CertificateStandardEntity> page = new PageImpl<>(List.of(standard));
            when(standardRepository.findByIsDeletedFalse(any(Pageable.class))).thenReturn(page);

            PaginatedResponse<CertificateStandardDTO.StandardListItem> response = certificateStandardService.listStandards(null, 0, 10, "name", "asc");

            assertEquals(1, response.getData().size());
            verify(standardRepository, never()).searchAndIsDeletedFalse(anyString(), any());
            verify(standardRepository, times(1)).findByIsDeletedFalse(any(Pageable.class));
        }
    }

    @Nested
    @DisplayName("Các phương thức quản lý kỹ năng cho chuẩn")
    class SkillManagementTests {

        @Test
        @DisplayName("addSkillsToStandard - Thành công")
        void addSkillsToStandard_Success() {
            when(standardRepository.findByIdWithSkillsAndIsDeletedFalse(standard.getId())).thenReturn(Optional.of(standard));
            when(skillRepository.findByIdInAndIsDeletedFalse(Set.of(10, 20))).thenReturn(List.of(skill1, skill2));

            certificateStandardService.addSkillsToStandard(standard.getId(), Set.of(10, 20));

            ArgumentCaptor<CertificateStandardEntity> captor = ArgumentCaptor.forClass(CertificateStandardEntity.class);
            verify(standardRepository).save(captor.capture());
            assertEquals(2, captor.getValue().getValidatedSkills().size());
        }

        @Test
        @DisplayName("removeSkillFromStandard - Thành công")
        void removeSkillFromStandard_Success() {
            standard.getValidatedSkills().add(skill1);
            when(standardRepository.findByIdWithSkillsAndIsDeletedFalse(standard.getId())).thenReturn(Optional.of(standard));
            when(skillRepository.findById(skill1.getId())).thenReturn(Optional.of(skill1));

            certificateStandardService.removeSkillFromStandard(standard.getId(), skill1.getId());

            ArgumentCaptor<CertificateStandardEntity> captor = ArgumentCaptor.forClass(CertificateStandardEntity.class);
            verify(standardRepository).save(captor.capture());
            assertTrue(captor.getValue().getValidatedSkills().isEmpty());
        }

        @Test
        @DisplayName("setSkillsForStandard - Thành công, ghi đè danh sách kỹ năng")
        void setSkillsForStandard_Success() {
            standard.getValidatedSkills().add(skill1); // Skill ban đầu
            when(standardRepository.findByIdWithSkillsAndIsDeletedFalse(standard.getId())).thenReturn(Optional.of(standard));
            when(skillRepository.findByIdInAndIsDeletedFalse(Set.of(20))).thenReturn(List.of(skill2)); // Skill mới

            certificateStandardService.setSkillsForStandard(standard.getId(), Set.of(20));

            ArgumentCaptor<CertificateStandardEntity> captor = ArgumentCaptor.forClass(CertificateStandardEntity.class);
            verify(standardRepository).save(captor.capture());
            CertificateStandardEntity updated = captor.getValue();

            assertEquals(1, updated.getValidatedSkills().size());
            assertFalse(updated.getValidatedSkills().contains(skill1));
            assertTrue(updated.getValidatedSkills().contains(skill2));
        }
    }
}