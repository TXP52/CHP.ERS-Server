//package com.chp.chpers.service;
//
//import com.chp.chpers.common.constant.ErrorEnum;
//import com.chp.chpers.common.exception.APIException;
//import com.chp.chpers.dto.CertificateTagDTO;
//import com.chp.chpers.entity.CertificateEntity;
//import com.chp.chpers.entity.CertificateTagEntity;
//import com.chp.chpers.model.PaginatedResponse;
//import com.chp.chpers.repository.CertificateTagRepository;
//import com.chp.chpers.service.impl.CertificateTagServiceImpl;
//import com.chp.chpers.util.CommonUtils;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Nested;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.*;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.PageImpl;
//import org.springframework.data.domain.Pageable;
//import org.springframework.data.domain.Sort;
//import org.springframework.data.jpa.domain.Specification;
//
//import java.time.LocalDateTime;
//import java.util.Collections;
//import java.util.HashSet;
//import java.util.List;
//import java.util.Optional;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.*;
//
//@ExtendWith(MockitoExtension.class)
//@DisplayName("Kiểm thử cho CertificateTagServiceImpl")
//class CertificateTagServiceImplTest {
//
//    @InjectMocks
//    private CertificateTagServiceImpl certificateTagService;
//
//    @Mock
//    private CertificateTagRepository tagRepository;
//
//    private CertificateTagEntity tag;
//
//    @BeforeEach
//    void setup() {
//        tag = CertificateTagEntity.builder()
//                .id(1)
//                .name("Cloud")
//                .description("Related to cloud computing")
//                .certificates(new HashSet<>())
//                .build();
//    }
//
//    @Nested
//    @DisplayName("Phương thức createTag")
//    class CreateTagTests {
//        private CertificateTagDTO.CreateTagRequest createRequest;
//
//        @BeforeEach
//        void setupRequest() {
//            createRequest = new CertificateTagDTO.CreateTagRequest("New Tag", "New Description");
//        }
//
//        @Test
//        @DisplayName("Thành công khi tạo tag mới")
//        void createTag_Success() {
//            try (MockedStatic<CommonUtils> mockedUtils = mockStatic(CommonUtils.class)) {
//                // Arrange
//                mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
//                when(tagRepository.findByNameIgnoreCase(createRequest.name())).thenReturn(Optional.empty());
//                when(tagRepository.save(any(CertificateTagEntity.class))).thenAnswer(inv -> {
//                    CertificateTagEntity savedTag = inv.getArgument(0);
//                    savedTag.setId(2); // Giả lập ID được sinh ra
//                    return savedTag;
//                });
//
//                // Act
//                CertificateTagDTO.TagDetail result = certificateTagService.createTag(createRequest);
//
//                // Assert
//                assertNotNull(result);
//                assertEquals(2, result.getId());
//                assertEquals("New Tag", result.getName());
//                assertEquals("admin", result.getCreatedBy());
//
//                verify(tagRepository).save(any(CertificateTagEntity.class));
//            }
//        }
//
//        @Test
//        @DisplayName("Thất bại khi tên tag đã tồn tại")
//        void createTag_ThrowsException_WhenNameIsDuplicate() {
//            when(tagRepository.findByNameIgnoreCase(createRequest.name())).thenReturn(Optional.of(tag));
//
//            APIException ex = assertThrows(APIException.class,
//                    () -> certificateTagService.createTag(createRequest));
//
//            assertEquals(ErrorEnum.DUPLICATE_ENTRY.getCode(), ex.getErrorCode());
//        }
//    }
//
//    @Nested
//    @DisplayName("Phương thức updateTag")
//    class UpdateTagTests {
//        private CertificateTagDTO.UpdateTagRequest updateRequest;
//
//        @BeforeEach
//        void setupRequest() {
//            updateRequest = new CertificateTagDTO.UpdateTagRequest("Updated Tag", "Updated Desc");
//        }
//
//        @Test
//        @DisplayName("Thành công khi cập nhật tag")
//        void updateTag_Success() {
//            try (MockedStatic<CommonUtils> mockedUtils = mockStatic(CommonUtils.class)) {
//                // Arrange
//                mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
//                when(tagRepository.findById(tag.getId())).thenReturn(Optional.of(tag));
//                when(tagRepository.findByNameIgnoreCase(updateRequest.name())).thenReturn(Optional.empty()); // Không có trùng lặp tên
//                when(tagRepository.save(any(CertificateTagEntity.class))).thenReturn(tag);
//
//                // Act
//                certificateTagService.updateTag(tag.getId(), updateRequest);
//
//                // Assert
//                ArgumentCaptor<CertificateTagEntity> captor = ArgumentCaptor.forClass(CertificateTagEntity.class);
//                verify(tagRepository).save(captor.capture());
//
//                assertEquals("Updated Tag", captor.getValue().getName());
//                assertEquals("admin", captor.getValue().getUpdatedBy());
//            }
//        }
//
//        @Test
//        @DisplayName("Thất bại khi không tìm thấy tag ID")
//        void updateTag_ThrowsException_WhenNotFound() {
//            when(tagRepository.findById(999)).thenReturn(Optional.empty());
//            assertThrows(APIException.class, () -> certificateTagService.updateTag(999, updateRequest));
//        }
//
//        @Test
//        @DisplayName("Thất bại khi đổi sang tên đã tồn tại ở một tag khác")
//        void updateTag_ThrowsException_WhenNewNameIsDuplicate() {
//            CertificateTagEntity anotherTag = CertificateTagEntity.builder().id(2).name("Existing Name").build();
//            when(tagRepository.findById(tag.getId())).thenReturn(Optional.of(tag));
//            when(tagRepository.findByNameIgnoreCase("Existing Name")).thenReturn(Optional.of(anotherTag));
//
//            CertificateTagDTO.UpdateTagRequest reqWithDuplicateName = new CertificateTagDTO.UpdateTagRequest("Existing Name", "Desc");
//
//            assertThrows(APIException.class, () -> certificateTagService.updateTag(tag.getId(), reqWithDuplicateName));
//        }
//
//        @Test
//        @DisplayName("Thành công khi tên không đổi (bỏ qua kiểm tra trùng lặp)")
//        void updateTag_Success_WhenNameIsUnchanged() {
//            // Arrange
//            CertificateTagDTO.UpdateTagRequest reqWithSameName = new CertificateTagDTO.UpdateTagRequest(tag.getName(), "Updated Desc");
//            when(tagRepository.findById(tag.getId())).thenReturn(Optional.of(tag));
//            when(tagRepository.save(any(CertificateTagEntity.class))).thenReturn(tag);
//
//            // Act
//            certificateTagService.updateTag(tag.getId(), reqWithSameName);
//
//            // Assert
//            // Xác minh rằng logic kiểm tra trùng lặp không được gọi
//            verify(tagRepository, never()).findByNameIgnoreCase(anyString());
//            verify(tagRepository).save(any(CertificateTagEntity.class));
//        }
//    }
//
//    @Nested
//    @DisplayName("Phương thức deleteTag")
//    class DeleteTagTests {
//
//        @Test
//        @DisplayName("Thành công khi xóa tag không được sử dụng")
//        void deleteTag_Success_WhenTagIsNotInUse() {
//            when(tagRepository.findById(tag.getId())).thenReturn(Optional.of(tag));
//            doNothing().when(tagRepository).delete(tag);
//
//            assertDoesNotThrow(() -> certificateTagService.deleteTag(tag.getId()));
//
//            verify(tagRepository).delete(tag);
//        }
//
//        @Test
//        @DisplayName("Thất bại khi tag đang được sử dụng bởi chứng chỉ")
//        void deleteTag_ThrowsException_WhenTagIsInUse() {
//            tag.getCertificates().add(new CertificateEntity()); // Giả lập tag đang được sử dụng
//            when(tagRepository.findById(tag.getId())).thenReturn(Optional.of(tag));
//
//            APIException ex = assertThrows(APIException.class, () -> certificateTagService.deleteTag(tag.getId()));
//            assertEquals(ErrorEnum.OPERATION_NOT_ALLOWED.getCode(), ex.getErrorCode());
//        }
//
//        @Test
//        @DisplayName("Thất bại khi không tìm thấy tag ID")
//        void deleteTag_ThrowsException_WhenNotFound() {
//            when(tagRepository.findById(999)).thenReturn(Optional.empty());
//            assertThrows(APIException.class, () -> certificateTagService.deleteTag(999));
//        }
//    }
//
//    @Nested
//    @DisplayName("Các phương thức lấy dữ liệu")
//    class GetterMethodsTests {
//
//        @Test
//        @DisplayName("getTagDetail - Thành công")
//        void getTagDetail_Success() {
//            when(tagRepository.findById(tag.getId())).thenReturn(Optional.of(tag));
//            CertificateTagDTO.TagDetail detail = certificateTagService.getTagDetail(tag.getId());
//            assertNotNull(detail);
//            assertEquals(tag.getName(), detail.getName());
//        }
//
//        @Test
//        @DisplayName("getAllTags - Trả về danh sách")
//        void getAllTags_Success() {
//            when(tagRepository.findAll(any(Sort.class))).thenReturn(List.of(tag));
//            List<CertificateTagDTO.TagListItem> result = certificateTagService.getAllTags();
//            assertEquals(1, result.size());
//        }
//
//        @Test
//        @DisplayName("listTags - Thành công khi có tìm kiếm")
//        void listTags_Success_WithSearchTerm() {
//            Page<CertificateTagEntity> page = new PageImpl<>(List.of(tag));
//            when(tagRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
//
//            PaginatedResponse<CertificateTagDTO.TagListItem> response = certificateTagService.listTags("cloud", 0, 10, "name", "asc");
//
//            assertEquals(1, response.getData().size());
//            verify(tagRepository).findAll(any(Specification.class), any(Pageable.class));
//        }
//
//        @Test
//        @DisplayName("listTags - Thành công khi không có tìm kiếm")
//        void listTags_Success_WithoutSearchTerm() {
//            Page<CertificateTagEntity> page = new PageImpl<>(List.of(tag));
//            when(tagRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
//
//            PaginatedResponse<CertificateTagDTO.TagListItem> response = certificateTagService.listTags(null, 0, 10, "name", "desc");
//
//            assertEquals(1, response.getData().size());
//            verify(tagRepository).findAll(any(Specification.class), any(Pageable.class));
//        }
//    }
//}