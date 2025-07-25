package com.chp.chpers.service;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.WorkExperienceDTO;
import com.chp.chpers.entity.CompanyCategoryEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.WorkExperienceEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CompanyCategoryRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.WorkExperienceRepository;
import com.chp.chpers.service.impl.WorkExperienceServiceImpl;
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

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Kiểm thử cho WorkExperienceServiceImpl")
class WorkExperienceServiceImplTest {

    @InjectMocks
    private WorkExperienceServiceImpl workExperienceService;

    @Mock
    private WorkExperienceRepository workExperienceRepo;
    @Mock
    private UserRepository userRepo;
    @Mock
    private CompanyCategoryRepository companyCategoryRepo;

    private UserEntity user;
    private CompanyCategoryEntity companyCategory;
    private WorkExperienceEntity workExperience;

    @BeforeEach
    void setup() {
        user = new UserEntity();
        user.setId(1);
        user.setUsername("testuser");

        companyCategory = new CompanyCategoryEntity();
        companyCategory.setId(101);
        companyCategory.setCompanyName("Test Company");

        workExperience = WorkExperienceEntity.builder()
                .id(1001)
                .user(user)
                .companyCategory(companyCategory)
                .companyNameSnapshot("Test Company")
                .positionTitle("Software Engineer")
                .startDate(LocalDate.of(2022, 1, 1))
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();
    }

    @Nested
    @DisplayName("Phương thức addWorkExperience")
    class AddWorkExperienceTests {

        private WorkExperienceDTO.CreateWorkExperienceRequest createRequest;

        @BeforeEach
        void setupRequest() {
            createRequest = new WorkExperienceDTO.CreateWorkExperienceRequest(
                    user.getId(),
                    companyCategory.getId(),
                    "Custom Snapshot Name",
                    "Senior Developer",
                    "Develop and maintain web applications.",
                    LocalDate.of(2023, 1, 1),
                    null,
                    true,
                    "Led a team of 3 developers."
            );
        }

        @Test
        @DisplayName("Thành công khi thêm kinh nghiệm làm việc mới")
        void addWorkExperience_Success() {
            // Arrange
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(companyCategoryRepo.findById(companyCategory.getId())).thenReturn(Optional.of(companyCategory));
            when(workExperienceRepo.save(any(WorkExperienceEntity.class))).thenAnswer(inv -> {
                WorkExperienceEntity saved = inv.getArgument(0);
                saved.setId(1002);
                return saved;
            });

            // Act
            Integer newId = workExperienceService.addWorkExperience(createRequest);

            // Assert
            assertNotNull(newId);
            assertEquals(1002, newId);

            ArgumentCaptor<WorkExperienceEntity> captor = ArgumentCaptor.forClass(WorkExperienceEntity.class);
            verify(workExperienceRepo).save(captor.capture());
            WorkExperienceEntity captured = captor.getValue();

            assertEquals(user, captured.getUser());
            assertEquals(companyCategory, captured.getCompanyCategory());
            assertEquals("Custom Snapshot Name", captured.getCompanyNameSnapshot());
            assertEquals("Senior Developer", captured.getPositionTitle());
            assertTrue(captured.getIsCurrentJob());
        }

        @Test
        @DisplayName("Thành công và tự động điền companyNameSnapshot khi nó null")
        void addWorkExperience_Success_AndAutoFillsSnapshot() {
            // Arrange
            WorkExperienceDTO.CreateWorkExperienceRequest requestWithoutSnapshot = new WorkExperienceDTO.CreateWorkExperienceRequest(
                    user.getId(), companyCategory.getId(), null, "Dev", null, LocalDate.now(), null, false, null
            );
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(companyCategoryRepo.findById(companyCategory.getId())).thenReturn(Optional.of(companyCategory));
            when(workExperienceRepo.save(any(WorkExperienceEntity.class))).thenReturn(new WorkExperienceEntity());

            // Act
            workExperienceService.addWorkExperience(requestWithoutSnapshot);

            // Assert
            ArgumentCaptor<WorkExperienceEntity> captor = ArgumentCaptor.forClass(WorkExperienceEntity.class);
            verify(workExperienceRepo).save(captor.capture());
            assertEquals("Test Company", captor.getValue().getCompanyNameSnapshot());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy người dùng")
        void addWorkExperience_ThrowsException_WhenUserNotFound() {
            when(userRepo.findById(999)).thenReturn(Optional.empty());
            WorkExperienceDTO.CreateWorkExperienceRequest req = new WorkExperienceDTO.CreateWorkExperienceRequest(999, 1, null, "Pos", null, LocalDate.now(), null, false, null);

            APIException ex = assertThrows(APIException.class, () -> workExperienceService.addWorkExperience(req));
            assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy danh mục công ty")
        void addWorkExperience_ThrowsException_WhenCompanyCategoryNotFound() {
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(companyCategoryRepo.findById(999)).thenReturn(Optional.empty());
            WorkExperienceDTO.CreateWorkExperienceRequest req = new WorkExperienceDTO.CreateWorkExperienceRequest(user.getId(), 999, null, "Pos", null, LocalDate.now(), null, false, null);

            APIException ex = assertThrows(APIException.class, () -> workExperienceService.addWorkExperience(req));
            assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
        }
    }

    @Nested
    @DisplayName("Phương thức updateWorkExperience")
    class UpdateWorkExperienceTests {

        private WorkExperienceDTO.UpdateWorkExperienceRequest updateRequest;

        @BeforeEach
        void setupRequest() {
            updateRequest = new WorkExperienceDTO.UpdateWorkExperienceRequest(
                    companyCategory.getId(), "Updated Snapshot", "Lead Engineer",
                    "Lead the backend team.", LocalDate.of(2024, 1, 1), null, true, "Released version 2.0."
            );
        }

        @Test
        @DisplayName("Thành công khi cập nhật kinh nghiệm làm việc")
        void updateWorkExperience_Success() {
            // Arrange
            try (MockedStatic<CommonUtils> mockedUtils = mockStatic(CommonUtils.class)) {
                mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
                mockedUtils.when(() -> CommonUtils.appendHistory(any(), any())).thenCallRealMethod();

                when(workExperienceRepo.findById(workExperience.getId())).thenReturn(Optional.of(workExperience));
                when(companyCategoryRepo.findById(companyCategory.getId())).thenReturn(Optional.of(companyCategory));

                // Act
                workExperienceService.updateWorkExperience(workExperience.getId(), updateRequest);

                // Assert
                ArgumentCaptor<WorkExperienceEntity> captor = ArgumentCaptor.forClass(WorkExperienceEntity.class);
                verify(workExperienceRepo).save(captor.capture());
                WorkExperienceEntity updated = captor.getValue();

                assertEquals("Lead Engineer", updated.getPositionTitle());
                assertTrue(updated.getIsCurrentJob());
                assertEquals("admin", updated.getUpdatedBy());
                assertEquals(1, updated.getHistory().size());
            }
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy WorkExperience ID")
        void updateWorkExperience_ThrowsException_WhenNotFound() {
            when(workExperienceRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> workExperienceService.updateWorkExperience(999, updateRequest));
        }
    }

    @Nested
    @DisplayName("Phương thức deleteWorkExperience")
    class DeleteWorkExperienceTests {

        @Test
        @DisplayName("Thành công khi xóa mềm kinh nghiệm làm việc")
        void deleteWorkExperience_Success() {
            // Arrange
            when(workExperienceRepo.findById(workExperience.getId())).thenReturn(Optional.of(workExperience));

            // Act
            workExperienceService.deleteWorkExperience(workExperience.getId());

            // Assert
            ArgumentCaptor<WorkExperienceEntity> captor = ArgumentCaptor.forClass(WorkExperienceEntity.class);
            verify(workExperienceRepo).save(captor.capture());
            assertTrue(captor.getValue().getIsDeleted());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy WorkExperience ID")
        void deleteWorkExperience_ThrowsException_WhenNotFound() {
            when(workExperienceRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> workExperienceService.deleteWorkExperience(999));
        }
    }

    @Nested
    @DisplayName("Phương thức getWorkExperienceDetail")
    class GetWorkExperienceDetailTests {

        @Test
        @DisplayName("Thành công khi lấy chi tiết")
        void getWorkExperienceDetail_Success() {
            // Arrange
            when(workExperienceRepo.findById(workExperience.getId())).thenReturn(Optional.of(workExperience));

            // Act
            WorkExperienceDTO.WorkExperienceDetail detail = workExperienceService.getWorkExperienceDetail(workExperience.getId());

            // Assert
            assertNotNull(detail);
            assertEquals(workExperience.getId(), detail.getId());
            assertEquals(user.getId(), detail.getUserId());
            assertEquals(companyCategory.getCompanyName(), detail.getCompanyCategoryName());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy hoặc đã bị xóa")
        void getWorkExperienceDetail_ThrowsException_WhenNotFoundOrDeleted() {
            // Case 1: Not found
            when(workExperienceRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> workExperienceService.getWorkExperienceDetail(999));

            // Case 2: Found but deleted
            workExperience.setIsDeleted(true);
            when(workExperienceRepo.findById(workExperience.getId())).thenReturn(Optional.of(workExperience));
            assertThrows(APIException.class, () -> workExperienceService.getWorkExperienceDetail(workExperience.getId()));
        }
    }

    @Nested
    @DisplayName("Phương thức listWorkExperiencesByUser")
    class ListWorkExperiencesByUserTests {

        @Test
        @DisplayName("Thành công và trả về danh sách đã phân trang")
        void listWorkExperiencesByUser_Success() {
            // Arrange
            Page<WorkExperienceEntity> page = new PageImpl<>(List.of(workExperience));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(workExperienceRepo.findByUser_IdAndIsDeletedFalse(eq(user.getId()), any(Pageable.class))).thenReturn(page);

            // Act
            PaginatedResponse<WorkExperienceDTO.WorkExperienceListItem> response = workExperienceService.listWorkExperiencesByUser(user.getId(), 0, 10, "startDate", "desc");

            // Assert
            assertNotNull(response);
            assertEquals(1, response.getData().size());
            assertEquals(workExperience.getId(), response.getData().get(0).getId());
        }

        @Test
        @DisplayName("Thành công khi người dùng không có kinh nghiệm nào")
        void listWorkExperiencesByUser_Success_WhenNoExperiences() {
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(workExperienceRepo.findByUser_IdAndIsDeletedFalse(anyInt(), any(Pageable.class))).thenReturn(Page.empty());

            PaginatedResponse<WorkExperienceDTO.WorkExperienceListItem> response = workExperienceService.listWorkExperiencesByUser(user.getId(), 0, 10, "startDate", "desc");

            assertNotNull(response);
            assertTrue(response.getData().isEmpty());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy người dùng")
        void listWorkExperiencesByUser_ThrowsException_WhenUserNotFound() {
            when(userRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> workExperienceService.listWorkExperiencesByUser(999, 0, 10, "startDate", "desc"));
        }
    }
}