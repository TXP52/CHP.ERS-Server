package com.chp.chpers.service;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.entity.SkillEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserSkillEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.SkillRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.UserSkillRepository;
import com.chp.chpers.service.impl.UserSkillServiceImpl;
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

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Kiểm thử cho UserSkillServiceImpl")
class UserSkillServiceImplTest {

    @InjectMocks
    private UserSkillServiceImpl userSkillService;

    @Mock
    private UserSkillRepository userSkillRepo;
    @Mock
    private UserRepository userRepo;
    @Mock
    private SkillRepository skillRepo;

    private UserEntity user;
    private SkillEntity skill;
    private UserSkillEntity userSkill;

    @BeforeEach
    void setup() {
        user = new UserEntity();
        user.setId(1);
        user.setUsername("testuser");

        skill = new SkillEntity();
        skill.setId(101);
        skill.setName("Java");

        userSkill = UserSkillEntity.builder()
                .id(1001)
                .user(user)
                .skill(skill)
                .isVerified(false)
                .description("Core Java programming")
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();
    }

    @Nested
    @DisplayName("Phương thức addUserSkill")
    class AddUserSkillTests {

        private UserSkillDTO.CreateUSRequest createRequest;

        @BeforeEach
        void setupRequest() {
            createRequest = new UserSkillDTO.CreateUSRequest(skill.getId(), "New skill description");
        }

        @Test
        @DisplayName("Thành công khi thêm kỹ năng mới cho người dùng")
        void addUserSkill_Success_WhenSkillIsNew() {
            // Arrange
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(skillRepo.findById(skill.getId())).thenReturn(Optional.of(skill));
            when(userSkillRepo.findByUser_IdAndSkill_Id(user.getId(), skill.getId())).thenReturn(Optional.empty());
            when(userSkillRepo.save(any(UserSkillEntity.class))).thenAnswer(inv -> {
                UserSkillEntity saved = inv.getArgument(0);
                saved.setId(1002); // Giả lập ID được sinh ra
                return saved;
            });

            // Act
            Integer newId = userSkillService.addUserSkill(user.getId(), createRequest);

            // Assert
            assertNotNull(newId);
            assertEquals(1002, newId);

            ArgumentCaptor<UserSkillEntity> captor = ArgumentCaptor.forClass(UserSkillEntity.class);
            verify(userSkillRepo).save(captor.capture());
            assertEquals(user, captor.getValue().getUser());
            assertEquals(skill, captor.getValue().getSkill());
            assertFalse(captor.getValue().getIsDeleted());
        }

        @Test
        @DisplayName("Thành công khi khôi phục kỹ năng đã bị xóa mềm")
        void addUserSkill_Success_WhenSkillIsRestored() {
            // Arrange
            userSkill.setIsDeleted(true); // Giả lập kỹ năng đã bị xóa
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(skillRepo.findById(skill.getId())).thenReturn(Optional.of(skill));
            when(userSkillRepo.findByUser_IdAndSkill_Id(user.getId(), skill.getId())).thenReturn(Optional.of(userSkill));

            // Act
            Integer restoredId = userSkillService.addUserSkill(user.getId(), createRequest);

            // Assert
            assertEquals(userSkill.getId(), restoredId);
            ArgumentCaptor<UserSkillEntity> captor = ArgumentCaptor.forClass(UserSkillEntity.class);
            verify(userSkillRepo).save(captor.capture());

            assertFalse(captor.getValue().getIsDeleted(), "Trường isDeleted phải được chuyển thành false");
            assertEquals("New skill description", captor.getValue().getDescription());
            assertNotNull(captor.getValue().getUpdatedAt());
        }

        @Test
        @DisplayName("Thất bại khi người dùng đã có kỹ năng và kỹ năng đang hoạt động")
        void addUserSkill_ThrowsException_WhenSkillAlreadyExistsAndIsActive() {
            // Arrange
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(skillRepo.findById(skill.getId())).thenReturn(Optional.of(skill));
            when(userSkillRepo.findByUser_IdAndSkill_Id(user.getId(), skill.getId())).thenReturn(Optional.of(userSkill)); // Kỹ năng đang hoạt động

            // Act & Assert
            APIException exception = assertThrows(APIException.class,
                    () -> userSkillService.addUserSkill(user.getId(), createRequest));

            assertEquals(ErrorEnum.INVALID_REQUEST.getCode(), exception.getErrorCode());
            assertEquals("Định dạng yêu cầu không hợp lệ", exception.getMessage());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy người dùng")
        void addUserSkill_ThrowsException_WhenUserNotFound() {
            when(userRepo.findById(999)).thenReturn(Optional.empty());

            APIException exception = assertThrows(APIException.class,
                    () -> userSkillService.addUserSkill(999, createRequest));

            assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), exception.getErrorCode());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy kỹ năng")
        void addUserSkill_ThrowsException_WhenSkillNotFound() {
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(skillRepo.findById(999)).thenReturn(Optional.empty());

            UserSkillDTO.CreateUSRequest requestWithInvalidSkill = new UserSkillDTO.CreateUSRequest(999, "desc");
            APIException exception = assertThrows(APIException.class,
                    () -> userSkillService.addUserSkill(user.getId(), requestWithInvalidSkill));

            assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), exception.getErrorCode());
        }
    }

    @Nested
    @DisplayName("Phương thức updateUserSkill")
    class UpdateUserSkillTests {

        private UserSkillDTO.UpdateUSRequest updateRequest;

        @BeforeEach
        void setupRequest() {
            updateRequest = new UserSkillDTO.UpdateUSRequest(true, "Updated description");
        }

        @Test
        @DisplayName("Thành công khi cập nhật kỹ năng của người dùng")
        void updateUserSkill_Success() {
            try (MockedStatic<CommonUtils> mockedUtils = mockStatic(CommonUtils.class)) {
                // Arrange
                mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
                mockedUtils.when(() -> CommonUtils.toUserSkillSnapshot(any(UserSkillEntity.class))).thenCallRealMethod();
                mockedUtils.when(() -> CommonUtils.appendHistory(any(), any())).thenCallRealMethod();
                when(userSkillRepo.findById(userSkill.getId())).thenReturn(Optional.of(userSkill));

                // Act
                userSkillService.updateUserSkill(userSkill.getId(), updateRequest);

                // Assert
                ArgumentCaptor<UserSkillEntity> captor = ArgumentCaptor.forClass(UserSkillEntity.class);
                verify(userSkillRepo).save(captor.capture());
                UserSkillEntity updated = captor.getValue();

                assertTrue(updated.getIsVerified());
                assertEquals("Updated description", updated.getDescription());
                assertNotNull(updated.getUpdatedAt());
                assertEquals("admin", updated.getUpdatedBy());
                assertEquals(1, updated.getHistory().size());
            }
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy UserSkill ID")
        void updateUserSkill_ThrowsException_WhenNotFound() {
            when(userSkillRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> userSkillService.updateUserSkill(999, updateRequest));
        }
    }

    @Nested
    @DisplayName("Phương thức removeUserSkill")
    class RemoveUserSkillTests {

        @Test
        @DisplayName("Thành công khi xóa mềm kỹ năng")
        void removeUserSkill_Success() {
            // Arrange
            when(userSkillRepo.findById(userSkill.getId())).thenReturn(Optional.of(userSkill));

            // Act
            userSkillService.removeUserSkill(userSkill.getId());

            // Assert
            ArgumentCaptor<UserSkillEntity> captor = ArgumentCaptor.forClass(UserSkillEntity.class);
            verify(userSkillRepo).save(captor.capture());
            assertTrue(captor.getValue().getIsDeleted());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy UserSkill ID")
        void removeUserSkill_ThrowsException_WhenNotFound() {
            when(userSkillRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> userSkillService.removeUserSkill(999));
        }
    }

    @Nested
    @DisplayName("Phương thức getUserSkillDetail")
    class GetUserSkillDetailTests {

        @Test
        @DisplayName("Thành công khi lấy chi tiết kỹ năng")
        void getUserSkillDetail_Success() {
            // Arrange
            when(userSkillRepo.findById(userSkill.getId())).thenReturn(Optional.of(userSkill));

            // Act
            UserSkillDTO.USDetail detail = userSkillService.getUserSkillDetail(userSkill.getId());

            // Assert
            assertNotNull(detail);
            assertEquals(userSkill.getId(), detail.getId());
            assertEquals(user.getId(), detail.getUserId());
            assertEquals(skill.getId(), detail.getSkillId());
            assertEquals(skill.getName(), detail.getSkillName());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy UserSkill ID")
        void getUserSkillDetail_ThrowsException_WhenNotFound() {
            when(userSkillRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> userSkillService.getUserSkillDetail(999));
        }
    }

    @Nested
    @DisplayName("Phương thức listUserSkillsByUser")
    class ListUserSkillsByUserTests {

        @Test
        @DisplayName("Thành công và trả về danh sách đã phân trang")
        void listUserSkillsByUser_Success() {
            // Arrange
            Page<UserSkillEntity> page = new PageImpl<>(List.of(userSkill));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(userSkillRepo.findByUser_IdAndIsDeletedFalseAndSkill_NameContainingIgnoreCase(eq(user.getId()), eq(""), any(Pageable.class)))
                    .thenReturn(page);

            // Act
            PaginatedResponse<UserSkillDTO.USListItem> response = userSkillService.listUserSkillsByUser(user.getId(), "", "skill.name", "asc", 0, 10);

            // Assert
            assertNotNull(response);
            assertEquals(1, response.getData().size());
            assertEquals(userSkill.getId(), response.getData().get(0).getId());
            assertEquals(skill.getName(), response.getData().get(0).getSkillName());
        }

        @Test
        @DisplayName("Thành công với tham số tìm kiếm")
        void listUserSkillsByUser_Success_WithSearchTerm() {
            Page<UserSkillEntity> page = new PageImpl<>(List.of(userSkill));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(userSkillRepo.findByUser_IdAndIsDeletedFalseAndSkill_NameContainingIgnoreCase(eq(user.getId()), eq("java"), any(Pageable.class)))
                    .thenReturn(page);

            userSkillService.listUserSkillsByUser(user.getId(), "java", "skill.name", "asc", 0, 10);

            verify(userSkillRepo).findByUser_IdAndIsDeletedFalseAndSkill_NameContainingIgnoreCase(eq(user.getId()), eq("java"), any(Pageable.class));
        }

        @Test
        @DisplayName("Thành công khi người dùng không có kỹ năng nào")
        void listUserSkillsByUser_Success_WhenNoSkills() {
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(userSkillRepo.findByUser_IdAndIsDeletedFalseAndSkill_NameContainingIgnoreCase(anyInt(), anyString(), any(Pageable.class)))
                    .thenReturn(Page.empty());

            PaginatedResponse<UserSkillDTO.USListItem> response = userSkillService.listUserSkillsByUser(user.getId(), "", "skill.name", "asc", 0, 10);

            assertNotNull(response);
            assertTrue(response.getData().isEmpty());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy người dùng")
        void listUserSkillsByUser_ThrowsException_WhenUserNotFound() {
            when(userRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> userSkillService.listUserSkillsByUser(999, "", "skill.name", "asc", 0, 10));
        }
    }
}