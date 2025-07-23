package com.chp.chpers.service;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.ProjectParticipationDTO;
import com.chp.chpers.entity.CompanyCategoryEntity;
import com.chp.chpers.entity.ProjectCategoryEntity;
import com.chp.chpers.entity.ProjectParticipationEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CompanyCategoryRepository;
import com.chp.chpers.repository.ProjectCategoryRepository;
import com.chp.chpers.repository.ProjectParticipationRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.impl.ProjectParticipationServiceImpl;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Kiểm thử cho ProjectParticipationServiceImpl")
class ProjectParticipationServiceImplTest {

    @InjectMocks
    private ProjectParticipationServiceImpl projectParticipationService;

    @Mock
    private ProjectParticipationRepository projectParticipationRepo;
    @Mock
    private UserRepository userRepo;
    @Mock
    private ProjectCategoryRepository projectCategoryRepo;
    @Mock
    private CompanyCategoryRepository companyCategoryRepo;

    private UserEntity user;
    private ProjectCategoryEntity projectCategory;
    private CompanyCategoryEntity companyCategory;
    private ProjectParticipationEntity projectParticipation;

    @BeforeEach
    void setup() {
        user = new UserEntity();
        user.setId(1);
        user.setUsername("testuser");

        projectCategory = new ProjectCategoryEntity();
        projectCategory.setId(101);
        projectCategory.setProjectName("E-commerce Website");

        companyCategory = new CompanyCategoryEntity();
        companyCategory.setId(201);
        companyCategory.setCompanyName("Partner Company");

        projectParticipation = ProjectParticipationEntity.builder()
                .id(1001)
                .user(user)
                .projectCategory(projectCategory)
                .workedForCompanyCategory(companyCategory)
                .projectNameSnapshot("E-commerce Website")
                .projectRole("Backend Developer")
                .startDate(LocalDate.of(2022, 1, 1))
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();
    }

    @Nested
    @DisplayName("Phương thức addProjectParticipation")
    class AddProjectParticipationTests {

        private ProjectParticipationDTO.CreateProjectParticipationRequest createRequest;

        @BeforeEach
        void setupRequest() {
            createRequest = new ProjectParticipationDTO.CreateProjectParticipationRequest(
                    user.getId(),
                    projectCategory.getId(),
                    companyCategory.getId(),
                    "Custom Project Name",
                    "Team Lead",
                    "Lead the development team.",
                    LocalDate.of(2023, 1, 1),
                    null,
                    5,
                    "Java, Spring Boot",
                    "Successfully launched the project on time."
            );
        }

        @Test
        @DisplayName("Thành công khi thêm mới kinh nghiệm dự án")
        void addProjectParticipation_Success() {
            // Arrange
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(projectCategoryRepo.findById(projectCategory.getId())).thenReturn(Optional.of(projectCategory));
            when(companyCategoryRepo.findById(companyCategory.getId())).thenReturn(Optional.of(companyCategory));
            when(projectParticipationRepo.save(any(ProjectParticipationEntity.class))).thenAnswer(inv -> {
                ProjectParticipationEntity saved = inv.getArgument(0);
                saved.setId(1002);
                return saved;
            });

            // Act
            Integer newId = projectParticipationService.addProjectParticipation(createRequest);

            // Assert
            assertNotNull(newId);
            assertEquals(1002, newId);

            ArgumentCaptor<ProjectParticipationEntity> captor = ArgumentCaptor.forClass(ProjectParticipationEntity.class);
            verify(projectParticipationRepo).save(captor.capture());
            ProjectParticipationEntity captured = captor.getValue();

            assertEquals(user, captured.getUser());
            assertEquals(projectCategory, captured.getProjectCategory());
            assertEquals(companyCategory, captured.getWorkedForCompanyCategory());
            assertEquals("Team Lead", captured.getProjectRole());
        }

        @Test
        @DisplayName("Thành công và tự động điền projectNameSnapshot khi nó null")
        void addProjectParticipation_Success_AndAutoFillsSnapshot() {
            // Arrange
            ProjectParticipationDTO.CreateProjectParticipationRequest reqWithoutSnapshot = new ProjectParticipationDTO.CreateProjectParticipationRequest(
                    user.getId(), projectCategory.getId(), null, null, "Dev", null, LocalDate.now(), null, null, null, null
            );
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(projectCategoryRepo.findById(projectCategory.getId())).thenReturn(Optional.of(projectCategory));
            when(projectParticipationRepo.save(any(ProjectParticipationEntity.class))).thenReturn(new ProjectParticipationEntity());

            // Act
            projectParticipationService.addProjectParticipation(reqWithoutSnapshot);

            // Assert
            ArgumentCaptor<ProjectParticipationEntity> captor = ArgumentCaptor.forClass(ProjectParticipationEntity.class);
            verify(projectParticipationRepo).save(captor.capture());
            assertEquals("E-commerce Website", captor.getValue().getProjectNameSnapshot());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy người dùng")
        void addProjectParticipation_ThrowsException_WhenUserNotFound() {
            when(userRepo.findById(999)).thenReturn(Optional.empty());
            ProjectParticipationDTO.CreateProjectParticipationRequest req = new ProjectParticipationDTO.CreateProjectParticipationRequest(999, 101, null, null, "Role", null, LocalDate.now(), null, null, null, null);
            assertThrows(APIException.class, () -> projectParticipationService.addProjectParticipation(req));
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy danh mục dự án")
        void addProjectParticipation_ThrowsException_WhenProjectCategoryNotFound() {
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(projectCategoryRepo.findById(999)).thenReturn(Optional.empty());
            ProjectParticipationDTO.CreateProjectParticipationRequest req = new ProjectParticipationDTO.CreateProjectParticipationRequest(user.getId(), 999, null, null, "Role", null, LocalDate.now(), null, null, null, null);
            assertThrows(APIException.class, () -> projectParticipationService.addProjectParticipation(req));
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy danh mục công ty (nếu được cung cấp)")
        void addProjectParticipation_ThrowsException_WhenCompanyCategoryNotFound() {
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(projectCategoryRepo.findById(projectCategory.getId())).thenReturn(Optional.of(projectCategory));
            when(companyCategoryRepo.findById(999)).thenReturn(Optional.empty());
            ProjectParticipationDTO.CreateProjectParticipationRequest req = new ProjectParticipationDTO.CreateProjectParticipationRequest(user.getId(), projectCategory.getId(), 999, null, "Role", null, LocalDate.now(), null, null, null, null);
            assertThrows(APIException.class, () -> projectParticipationService.addProjectParticipation(req));
        }
    }

    @Nested
    @DisplayName("Phương thức updateProjectParticipation")
    class UpdateProjectParticipationTests {

        private ProjectParticipationDTO.UpdateProjectParticipationRequest updateRequest;

        @BeforeEach
        void setupRequest() {
            updateRequest = new ProjectParticipationDTO.UpdateProjectParticipationRequest(
                    projectCategory.getId(), companyCategory.getId(), "Updated Snapshot", "Senior Engineer",
                    "Updated responsibilities", LocalDate.of(2023, 5, 5), null, 10, "Go, gRPC", "Refactored the entire module."
            );
        }

        @Test
        @DisplayName("Thành công khi cập nhật kinh nghiệm dự án")
        void updateProjectParticipation_Success() {
            // Arrange
            try (MockedStatic<CommonUtils> mockedUtils = mockStatic(CommonUtils.class)) {
                mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
                mockedUtils.when(() -> CommonUtils.appendHistory(any(), any())).thenCallRealMethod();

                when(projectParticipationRepo.findById(projectParticipation.getId())).thenReturn(Optional.of(projectParticipation));
                when(projectCategoryRepo.findById(projectCategory.getId())).thenReturn(Optional.of(projectCategory));
                when(companyCategoryRepo.findById(companyCategory.getId())).thenReturn(Optional.of(companyCategory));

                // Act
                projectParticipationService.updateProjectParticipation(projectParticipation.getId(), updateRequest);

                // Assert
                ArgumentCaptor<ProjectParticipationEntity> captor = ArgumentCaptor.forClass(ProjectParticipationEntity.class);
                verify(projectParticipationRepo).save(captor.capture());
                ProjectParticipationEntity updated = captor.getValue();

                assertEquals("Senior Engineer", updated.getProjectRole());
                assertEquals("Updated Snapshot", updated.getProjectNameSnapshot());
                assertEquals("admin", updated.getUpdatedBy());
                assertEquals(1, updated.getHistory().size());
            }
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy ProjectParticipation ID")
        void updateProjectParticipation_ThrowsException_WhenNotFound() {
            when(projectParticipationRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> projectParticipationService.updateProjectParticipation(999, updateRequest));
        }
    }

    @Nested
    @DisplayName("Phương thức deleteProjectParticipation")
    class DeleteProjectParticipationTests {

        @Test
        @DisplayName("Thành công khi xóa mềm kinh nghiệm dự án")
        void deleteProjectParticipation_Success() {
            // Arrange
            when(projectParticipationRepo.findById(projectParticipation.getId())).thenReturn(Optional.of(projectParticipation));

            // Act
            projectParticipationService.deleteProjectParticipation(projectParticipation.getId());

            // Assert
            ArgumentCaptor<ProjectParticipationEntity> captor = ArgumentCaptor.forClass(ProjectParticipationEntity.class);
            verify(projectParticipationRepo).save(captor.capture());
            assertTrue(captor.getValue().getIsDeleted());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy ProjectParticipation ID")
        void deleteProjectParticipation_ThrowsException_WhenNotFound() {
            when(projectParticipationRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> projectParticipationService.deleteProjectParticipation(999));
        }
    }

    @Nested
    @DisplayName("Phương thức getProjectParticipationDetail")
    class GetProjectParticipationDetailTests {

        @Test
        @DisplayName("Thành công khi lấy chi tiết")
        void getProjectParticipationDetail_Success() {
            // Arrange
            when(projectParticipationRepo.findById(projectParticipation.getId())).thenReturn(Optional.of(projectParticipation));

            // Act
            ProjectParticipationDTO.ProjectParticipationDetail detail = projectParticipationService.getProjectParticipationDetail(projectParticipation.getId());

            // Assert
            assertNotNull(detail);
            assertEquals(projectParticipation.getId(), detail.getId());
            assertEquals(user.getId(), detail.getUserId());
            assertEquals(projectCategory.getProjectName(), detail.getProjectCategoryName());
            assertEquals(companyCategory.getCompanyName(), detail.getWorkedForCompanyCategoryName());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy hoặc đã bị xóa")
        void getProjectParticipationDetail_ThrowsException_WhenNotFoundOrDeleted() {
            // Case 1: Not found
            when(projectParticipationRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> projectParticipationService.getProjectParticipationDetail(999));

            // Case 2: Found but deleted
            projectParticipation.setIsDeleted(true);
            when(projectParticipationRepo.findById(projectParticipation.getId())).thenReturn(Optional.of(projectParticipation));
            assertThrows(APIException.class, () -> projectParticipationService.getProjectParticipationDetail(projectParticipation.getId()));
        }
    }

    @Nested
    @DisplayName("Phương thức listProjectParticipationsByUser")
    class ListProjectParticipationsByUserTests {

        @Test
        @DisplayName("Thành công và trả về danh sách đã phân trang")
        void listProjectParticipationsByUser_Success() {
            // Arrange
            Page<ProjectParticipationEntity> page = new PageImpl<>(List.of(projectParticipation));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(projectParticipationRepo.findByUser_IdAndIsDeletedFalse(eq(user.getId()), any(Pageable.class))).thenReturn(page);

            // Act
            PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem> response = projectParticipationService.listProjectParticipationsByUser(user.getId(), 0, 10, "startDate", "desc");

            // Assert
            assertNotNull(response);
            assertEquals(1, response.getData().size());
            assertEquals(projectParticipation.getId(), response.getData().get(0).getId());
        }

        @Test
        @DisplayName("Thành công khi người dùng không có kinh nghiệm nào")
        void listProjectParticipationsByUser_Success_WhenNoParticipations() {
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(projectParticipationRepo.findByUser_IdAndIsDeletedFalse(anyInt(), any(Pageable.class))).thenReturn(Page.empty());

            PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem> response = projectParticipationService.listProjectParticipationsByUser(user.getId(), 0, 10, "startDate", "desc");

            assertNotNull(response);
            assertTrue(response.getData().isEmpty());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy người dùng")
        void listProjectParticipationsByUser_ThrowsException_WhenUserNotFound() {
            when(userRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> projectParticipationService.listProjectParticipationsByUser(999, 0, 10, "startDate", "desc"));
        }
    }
}