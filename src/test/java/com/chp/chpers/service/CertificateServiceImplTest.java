package com.chp.chpers.service;

import com.chp.chpers.common.constant.CertificateTypeEnum;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.impl.CertificateServiceImpl;
import com.chp.chpers.util.CommonUtils;
import com.chp.chpers.util.FileLocationHelper;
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
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import jakarta.persistence.criteria.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Kiểm thử cho CertificateServiceImpl")
class CertificateServiceImplTest {

    @InjectMocks
    private CertificateServiceImpl certificateService;

    @Mock private CertificateRepository certificateRepo;
    @Mock private UserRepository userRepo;
    @Mock private CertificateTagRepository tagRepo;
    @Mock private UserSkillRepository userSkillRepo;
    @Mock private UserCertificateValidatesUserSkillRepository userCertValidatesSkillRepo;
    @Mock private AsyncFileService asyncFileService;
    @Mock private FileLocationHelper fileLocationHelper;

    private UserEntity user;
    private CertificateEntity certificate;
    private MultipartFile mockFile;

    @BeforeEach
    void setUp() {
        user = new UserEntity();
        user.setId(1);
        user.setUsername("testuser");

        certificate = CertificateEntity.builder()
                .id(101)
                .user(user)
                .name("Bằng Đại học Bách Khoa")
                .certificateType(CertificateTypeEnum.BACHELORS)
                .institution("Đại học Bách Khoa Hà Nội")
                .isDeleted(false)
                .version(1)
                .tags(new HashSet<>())
                .validatedUserSkills(new HashSet<>())
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();

        mockFile = new MockMultipartFile("file", "test.pdf", "application/pdf", "test data".getBytes());

        BiConsumer<Integer, String> updater = (certId, fileUrl) -> {
            certificateRepo.findById(certId).ifPresent(cert -> {
                cert.setFileUrl(fileUrl);
                certificateRepo.save(cert);
            });
        };
        ReflectionTestUtils.setField(certificateService, "certificateFileUpdater", updater);
    }

    @Nested
    @DisplayName("Phương thức createCertificate")
    class CreateCertificateTests {
        private CertificateDTO.CreateCertificateRequest createRequest;

        @BeforeEach
        void setup() {
            createRequest = new CertificateDTO.CreateCertificateRequest(
                    user.getId(), CertificateTypeEnum.OTHER, "Chứng chỉ AWS", "Amazon", "Cloud Computing",
                    "Associate", LocalDate.now(), null, Set.of("Cloud", "AWS"), null
            );
        }

        @Test
        @DisplayName("createCertificate_SuccessWithFileUrlOnly - Thành công khi chỉ cung cấp fileUrl, không upload file")
        void createCertificate_SuccessWithFileUrlOnly() {
            // Arrange
            CertificateDTO.CreateCertificateRequest requestWithUrl = new CertificateDTO.CreateCertificateRequest(
                    user.getId(), CertificateTypeEnum.OTHER, "Chứng chỉ", "Institution", null, null,
                    LocalDate.now(), null, Collections.emptySet(), "http://example.com/cert.pdf"
            );
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(certificateRepo.save(any(CertificateEntity.class))).thenReturn(new CertificateEntity());

            // Act
            certificateService.createCertificate(requestWithUrl, null);

            // Assert
            ArgumentCaptor<CertificateEntity> captor = ArgumentCaptor.forClass(CertificateEntity.class);
            verify(certificateRepo).save(captor.capture());
            // Xác minh rằng fileUrl được gán đúng
            assertEquals("http://example.com/cert.pdf", captor.getValue().getFileUrl());
            // Xác minh rằng logic upload file không được gọi
            verify(asyncFileService, never()).uploadAndAssociateFile(any(), any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("createCertificate_SuccessWithNoTags - Thành công khi không có tag nào được cung cấp")
        void createCertificate_SuccessWithNoTags() {
            // Arrange
            createRequest = new CertificateDTO.CreateCertificateRequest(
                    user.getId(), CertificateTypeEnum.OTHER, "Cert", "Inst", null, null, LocalDate.now(), null,
                    Collections.emptySet(), // <-- Quan trọng: tagNames rỗng
                    null
            );
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(certificateRepo.save(any(CertificateEntity.class))).thenReturn(certificate);

            // Act
            certificateService.createCertificate(createRequest, null);

            // Assert
            ArgumentCaptor<CertificateEntity> captor = ArgumentCaptor.forClass(CertificateEntity.class);
            verify(certificateRepo).save(captor.capture());
            // Xác minh rằng không có tag nào được thêm vào
            assertTrue(captor.getValue().getTags().isEmpty());
            // Xác minh rằng không có tương tác nào với tagRepo
            verify(tagRepo, never()).findByNameIgnoreCase(anyString());
        }

        @Test
        @DisplayName("createCertificate_ThrowsException_WhenFileReadFails - Thất bại khi đọc file bị lỗi IOException")
        void createCertificate_ThrowsException_WhenFileReadFails() throws IOException {
            // Arrange
            // Tạo một mock đặc biệt có thể ném ra lỗi
            MultipartFile failingFile = mock(MultipartFile.class);
            when(failingFile.isEmpty()).thenReturn(false);
            when(failingFile.getBytes()).thenThrow(new IOException("Test IO Exception"));

            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(certificateRepo.save(any(CertificateEntity.class))).thenReturn(certificate);

            // Act & Assert
            APIException exception = assertThrows(APIException.class,
                    () -> certificateService.createCertificate(createRequest, failingFile)
            );

            // Xác minh rằng exception được ném ra từ khối catch
            assertEquals(ErrorEnum.STORAGE_ERROR.getCode(), exception.getErrorCode());
            assertTrue(exception.getMessage().contains("Lỗi khi đọc nội dung file"));
        }

        @Test
        @DisplayName("createCertificate - Phải kích hoạt logic upload file khi file hợp lệ được cung cấp")
        void createCertificate_ShouldTriggerFileUpload_WhenFileIsPresent() throws IOException {
            // Arrange
            CertificateDTO.CreateCertificateRequest request = new CertificateDTO.CreateCertificateRequest(
                    user.getId(), CertificateTypeEnum.OTHER, "Chứng chỉ AWS", "Amazon", null,
                    null, LocalDate.now(), null, Collections.emptySet(), null
            );

            // Giả lập User được tìm thấy
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));

            // Rất quan trọng: Giả lập việc lưu certificate lần đầu và trả về một đối tượng
            // có ID (ví dụ: 102) để các bước sau có thể sử dụng.
            CertificateEntity savedCertWithId = new CertificateEntity();
            savedCertWithId.setId(102);
            savedCertWithId.setUser(user);
            when(certificateRepo.save(any(CertificateEntity.class))).thenReturn(savedCertWithId);

            // Giả lập các helper để trả về giá trị định sẵn
            when(fileLocationHelper.generateDestinationPath(anyString(), anyInt(), anyString(), anyString()))
                    .thenReturn("path/to/save");
            when(fileLocationHelper.generateNewFileName(anyString(), anyInt(), anyString(), any(MultipartFile.class)))
                    .thenReturn("new-filename.pdf");

            // Sử dụng ArgumentCaptor để "bắt" lại các giá trị được truyền cho asyncFileService
            ArgumentCaptor<byte[]> contentCaptor = ArgumentCaptor.forClass(byte[].class);
            ArgumentCaptor<String> fileNameCaptor = ArgumentCaptor.forClass(String.class);
            ArgumentCaptor<String> contentTypeCaptor = ArgumentCaptor.forClass(String.class);
            ArgumentCaptor<String> pathCaptor = ArgumentCaptor.forClass(String.class);
            ArgumentCaptor<Integer> idCaptor = ArgumentCaptor.forClass(Integer.class);


            // Act
            certificateService.createCertificate(request, mockFile);

            // Assert
            // Xác minh rằng tất cả các dòng lệnh bên trong khối `if` đã được gọi chính xác 1 lần
            verify(fileLocationHelper, times(1)).generateDestinationPath(
                    eq("users"), eq(user.getId()), eq(user.getUsername()), eq("certificates")
            );
            verify(fileLocationHelper, times(1)).generateNewFileName(
                    eq("CERT"), eq(savedCertWithId.getId()), eq(request.name()), eq(mockFile)
            );

            // Xác minh rằng asyncFileService.uploadAndAssociateFile đã được gọi với các tham số đúng
            verify(asyncFileService, times(1)).uploadAndAssociateFile(
                    contentCaptor.capture(),
                    fileNameCaptor.capture(),
                    contentTypeCaptor.capture(),
                    pathCaptor.capture(),
                    idCaptor.capture(),
                    any(BiConsumer.class)
            );

            // Kiểm tra giá trị của các tham số đã được "bắt" lại
            assertArrayEquals("test data".getBytes(), contentCaptor.getValue());
            assertEquals("new-filename.pdf", fileNameCaptor.getValue());
            assertEquals("application/pdf", contentTypeCaptor.getValue());
            assertEquals("path/to/save", pathCaptor.getValue());
            assertEquals(102, idCaptor.getValue());
        }

    }

    @Nested
    @DisplayName("Phương thức updateCertificate")
    class UpdateCertificateTests {
        private CertificateDTO.UpdateCertificateRequest updateRequest;

        @BeforeEach
        void setup() {
            updateRequest = new CertificateDTO.UpdateCertificateRequest(
                    CertificateTypeEnum.OTHER, "Chứng chỉ AWS Updated", "AWS", "Cloud", "Pro", LocalDate.now(), null, Set.of("DevOps"), Set.of(201), "http://new.url"
            );
        }

        @Test
        @DisplayName("updateCertificate_SuccessWithNoTagsOrSkills - Thành công khi không có tag hoặc skill nào được cung cấp")
        void updateCertificate_SuccessWithNoTagsOrSkills() {
            // Arrange
            updateRequest = new CertificateDTO.UpdateCertificateRequest(
                    CertificateTypeEnum.OTHER, "Name", "Inst", null, null, LocalDate.now(), null,
                    null,
                    null,
                    null
            );
            when(certificateRepo.findById(certificate.getId())).thenReturn(Optional.of(certificate));

            // Act
            certificateService.updateCertificate(certificate.getId(), updateRequest, null);

            // Assert
            ArgumentCaptor<CertificateEntity> captor = ArgumentCaptor.forClass(CertificateEntity.class);
            verify(certificateRepo).save(captor.capture());
            // Xác minh rằng danh sách tag trống
            assertTrue(captor.getValue().getTags().isEmpty());
            // Xác minh rằng không có tương tác nào với userCertValidatesSkillRepo
            verify(userCertValidatesSkillRepo, never()).save(any());
        }

        @Test
        @DisplayName("updateCertificate_SuccessWhenTagIsNew - Thành công khi tag chưa tồn tại và được tạo mới")
        void updateCertificate_SuccessWhenTagIsNew() {
            // Arrange
            when(certificateRepo.findById(certificate.getId())).thenReturn(Optional.of(certificate));
            // Giả lập tag "DevOps" chưa tồn tại
            when(tagRepo.findByNameIgnoreCase("DevOps")).thenReturn(Optional.empty());
            // Mock việc lưu tag mới
            when(tagRepo.save(any(CertificateTagEntity.class))).thenReturn(new CertificateTagEntity());
            // Giả lập userSkill tồn tại
            when(userSkillRepo.findById(201)).thenReturn(Optional.of(new UserSkillEntity(201, user, new SkillEntity(), false, null, null, null, null, null, null, false, 1, null)));

            // Act
            certificateService.updateCertificate(certificate.getId(), updateRequest, null);

            // Assert
            // Xác minh rằng phương thức save của tagRepo đã được gọi để tạo tag mới
            verify(tagRepo, times(1)).save(any(CertificateTagEntity.class));
        }

        @Test
        @DisplayName("updateCertificate_ThrowsException_WhenUserSkillBelongsToAnotherUser - Thất bại khi UserSkill không thuộc về User của chứng chỉ")
        void updateCertificate_ThrowsException_WhenUserSkillBelongsToAnotherUser() {
            // Arrange
            // Tạo một user khác
            UserEntity anotherUser = new UserEntity();
            anotherUser.setId(2);
            // Tạo một skill thuộc về user khác đó
            UserSkillEntity skillOfAnotherUser = new UserSkillEntity();
            skillOfAnotherUser.setId(202);
            skillOfAnotherUser.setUser(anotherUser);

            when(certificateRepo.findById(certificate.getId())).thenReturn(Optional.of(certificate));
            when(userSkillRepo.findById(202)).thenReturn(Optional.of(skillOfAnotherUser));

            // Tạo request với userSkillId không hợp lệ
            CertificateDTO.UpdateCertificateRequest requestWithWrongUserSkill = new CertificateDTO.UpdateCertificateRequest(
                    CertificateTypeEnum.OTHER, "Test", "Test", null, null, LocalDate.now(), null, null, Set.of(202), null
            );

            // Act & Assert
            // Xác minh rằng APIException được ném ra với thông báo chính xác
            APIException exception = assertThrows(APIException.class,
                    () -> certificateService.updateCertificate(certificate.getId(), requestWithWrongUserSkill, null)
            );
            assertEquals(ErrorEnum.INVALID_REQUEST.getCode(), exception.getErrorCode());
            assertTrue(exception.getMessage().contains("Định dạng yêu cầu không hợp lệ"));
        }

        @Test
        @DisplayName("updateCertificate_SuccessAndTriggersFileUpload - Thành công và kích hoạt logic upload file khi file hợp lệ")
        void updateCertificate_SuccessAndTriggersFileUpload() throws IOException {
            // Arrange
            when(certificateRepo.findById(certificate.getId())).thenReturn(Optional.of(certificate));
            // Giả lập các helper để trả về giá trị định sẵn
            when(fileLocationHelper.generateDestinationPath(anyString(), anyInt(), anyString(), anyString())).thenReturn("path/to/save");
            when(fileLocationHelper.generateNewFileName(anyString(), anyInt(), anyString(), any(MultipartFile.class))).thenReturn("new-filename.pdf");
            when(userSkillRepo.findById(anyInt())).thenReturn(Optional.of(new UserSkillEntity(201, user, new SkillEntity(), false, null, null, null, null, null, null, false, 1, null)));

            // Act
            certificateService.updateCertificate(certificate.getId(), updateRequest, mockFile);

            // Assert
            // Xác minh rằng các helper và service bất đồng bộ đã được gọi với đúng tham số
            verify(fileLocationHelper, times(1)).generateDestinationPath(
                    eq("users"), eq(user.getId()), eq(user.getUsername()), eq("certificates")
            );
            verify(fileLocationHelper, times(1)).generateNewFileName(
                    eq("CERT"), eq(certificate.getId()), eq(updateRequest.name()), eq(mockFile)
            );
            verify(asyncFileService, times(1)).uploadAndAssociateFile(
                    eq(mockFile.getBytes()),
                    eq("new-filename.pdf"),
                    eq(mockFile.getContentType()),
                    eq("path/to/save"),
                    eq(certificate.getId()),
                    any(BiConsumer.class)
            );
        }

        @Test
        @DisplayName("updateCertificate_SuccessWithNoFileAndNoUrl - Thành công khi không có file và không có fileUrl")
        void updateCertificate_SuccessWithNoFileAndNoUrl() {
            updateRequest = new CertificateDTO.UpdateCertificateRequest(
                    CertificateTypeEnum.OTHER, "Name", "Inst", null, null, LocalDate.now(), null, null, null, null
            );
            when(certificateRepo.findById(certificate.getId())).thenReturn(Optional.of(certificate));

            certificateService.updateCertificate(certificate.getId(), updateRequest, null);

            ArgumentCaptor<CertificateEntity> captor = ArgumentCaptor.forClass(CertificateEntity.class);
            verify(certificateRepo).save(captor.capture());
            assertNull(captor.getValue().getFileUrl());
        }

        @Test
        @DisplayName("updateCertificate_ThrowsException_WhenFileReadFails - Thất bại khi đọc file bị lỗi IOException")
        void updateCertificate_ThrowsException_WhenFileReadFails() throws IOException {
            MultipartFile failingFile = mock(MultipartFile.class);
            when(failingFile.isEmpty()).thenReturn(false);
            when(failingFile.getBytes()).thenThrow(new IOException("Test IO Exception"));

            when(certificateRepo.findById(certificate.getId())).thenReturn(Optional.of(certificate));
            // Cần mock cả userSkillRepo vì nó được gọi trước khi xử lý file
            when(userSkillRepo.findById(anyInt())).thenReturn(Optional.of(new UserSkillEntity(201, user, new SkillEntity(), false, null, null, null, null, null, null, false, 1, null)));

            CertificateDTO.UpdateCertificateRequest req = new CertificateDTO.UpdateCertificateRequest(CertificateTypeEnum.OTHER, "Name", null, null, null, LocalDate.now(), null, null, Set.of(201), null);
            assertThrows(APIException.class, () -> certificateService.updateCertificate(certificate.getId(), req, failingFile));
        }
    }

    @Nested
    @DisplayName("Phương thức listCertificatesByUser (overloaded)")
    class ListCertificatesByUserTests {
        @Test
        @DisplayName("Bản 5 tham số - Thành công và trả về dữ liệu")
        void listCertificatesByUser_5Params_Success() {
            Page<CertificateEntity> page = new PageImpl<>(List.of(certificate));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(certificateRepo.findByUser_IdAndIsDeletedFalse(eq(user.getId()), any(Pageable.class))).thenReturn(page);

            PaginatedResponse<CertificateDTO.CertificateListItem> response = certificateService.listCertificatesByUser(user.getId(), "issueDate", "desc", 0, 10);

            assertNotNull(response);
            assertEquals(1, response.getData().size());
            verify(certificateRepo, times(1)).findByUser_IdAndIsDeletedFalse(anyInt(), any(Pageable.class));
            verify(certificateRepo, never()).findAll(any(Specification.class), any(Pageable.class));
        }

        @Test
        @DisplayName("Bản 5 tham số - Thành công với sortBy và sortDir là null")
        void listCertificatesByUser_5Params_SuccessWithNullSortParams() {
            Page<CertificateEntity> page = new PageImpl<>(List.of(certificate));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(certificateRepo.findByUser_IdAndIsDeletedFalse(eq(user.getId()), any(Pageable.class))).thenReturn(page);

            certificateService.listCertificatesByUser(user.getId(), null, null, 0, 10);

            verify(certificateRepo, times(1)).findByUser_IdAndIsDeletedFalse(anyInt(), any(Pageable.class));
        }

        @Test
        @DisplayName("Bản 5 tham số - Thất bại khi User không tồn tại")
        void listCertificatesByUser_5Params_ThrowsException_WhenUserNotFound() {
            when(userRepo.findById(999)).thenReturn(Optional.empty());
            assertThrows(APIException.class, () -> certificateService.listCertificatesByUser(999, "name", "asc", 0, 10));
        }

        @Test
        @DisplayName("Bản 5 tham số - Thành công khi certificate không có standard")
        void listCertificatesByUser_5Params_SuccessWhenStandardIsNull() {
            certificate.setStandard(null); // Đảm bảo standard là null
            Page<CertificateEntity> page = new PageImpl<>(List.of(certificate));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(certificateRepo.findByUser_IdAndIsDeletedFalse(eq(user.getId()), any(Pageable.class))).thenReturn(page);

            PaginatedResponse<CertificateDTO.CertificateListItem> response = certificateService.listCertificatesByUser(user.getId(), "name", "asc", 0, 10);

            assertNotNull(response);
            assertNull(response.getData().get(0).getStandardName());
        }

        @Test
        @DisplayName("Bản 6 tham số - Thành công với tìm kiếm")
        void listCertificatesByUser_6Params_WithSearchTerm() {
            Page<CertificateEntity> page = new PageImpl<>(List.of(certificate));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(certificateRepo.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

            PaginatedResponse<CertificateDTO.CertificateListItem> response = certificateService.listCertificatesByUser(user.getId(), "Bách Khoa", "name", "asc", 0, 10);

            assertNotNull(response);
            assertEquals(1, response.getData().size());
            verify(certificateRepo, times(1)).findAll(any(Specification.class), any(Pageable.class));
            verify(certificateRepo, never()).findByUser_IdAndIsDeletedFalse(anyInt(), any(Pageable.class));
        }
        @Test
        @DisplayName("Bản 6 tham số - Thành công và không có tìm kiếm")
        void listCertificatesByUser_6Params_WithoutSearchTerm() {
            // Arrange
            Page<CertificateEntity> page = new PageImpl<>(List.of(certificate));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(certificateRepo.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

            ArgumentCaptor<Specification<CertificateEntity>> specCaptor = ArgumentCaptor.forClass(Specification.class);

            // Act: Gọi với searchTerm là null
            certificateService.listCertificatesByUser(user.getId(), null, "name", "asc", 0, 10);

            // Assert
            verify(certificateRepo).findAll(specCaptor.capture(), any(Pageable.class));
            Specification<CertificateEntity> capturedSpec = specCaptor.getValue();

            assertNotNull(capturedSpec);
        }
        @Test
        @DisplayName("Bản 6 tham số (tìm kiếm) - Xác minh logic của Specification được xây dựng chính xác")
        void listCertificatesByUser_6Params_WithSearchTerm_CorrectlyBuildsSpecification() {
            // --- Arrange ---
            String searchTerm = "Bách Khoa";
            Page<CertificateEntity> page = new PageImpl<>(List.of(certificate));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(certificateRepo.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

            // Mock các thành phần của Criteria API để kiểm tra logic bên trong Specification
            Root<CertificateEntity> root = mock(Root.class);
            CriteriaQuery<?> query = mock(CriteriaQuery.class);
            CriteriaBuilder cb = mock(CriteriaBuilder.class);
            Path namePath = mock(Path.class);
            Path institutionPath = mock(Path.class);
            Path userPath = mock(Path.class);
            Path userIdPath = mock(Path.class);
            Path isDeletedPath = mock(Path.class);
            Predicate namePredicate = mock(Predicate.class);
            Predicate institutionPredicate = mock(Predicate.class);
            Predicate orPredicate = mock(Predicate.class);

            // Giả lập các lời gọi method chaining
            when(root.get("user")).thenReturn(userPath);
            when(userPath.get("id")).thenReturn(userIdPath);
            when(root.get("isDeleted")).thenReturn(isDeletedPath);
            when(root.get("name")).thenReturn(namePath);
            when(root.get("institution")).thenReturn(institutionPath);
            when(cb.lower(any(Path.class))).thenAnswer(invocation -> invocation.getArgument(0)); // Trả về chính path đó
            when(cb.like(namePath, "%bách khoa%")).thenReturn(namePredicate);
            when(cb.like(institutionPath, "%bách khoa%")).thenReturn(institutionPredicate);
            when(cb.or(namePredicate, institutionPredicate)).thenReturn(orPredicate);

            // Bắt giữ (capture) đối tượng Specification được truyền vào
            ArgumentCaptor<Specification<CertificateEntity>> specCaptor = ArgumentCaptor.forClass(Specification.class);

            // --- Act ---
            certificateService.listCertificatesByUser(user.getId(), searchTerm, "name", "asc", 0, 10);

            // --- Assert ---
            // Xác minh `findAll` đã được gọi và bắt giữ Specification
            verify(certificateRepo).findAll(specCaptor.capture(), any(Pageable.class));
            Specification<CertificateEntity> capturedSpec = specCaptor.getValue();

            // Thực thi phương thức toPredicate của Specification bị bắt giữ với các mock object
            capturedSpec.toPredicate(root, query, cb);

            // **Kiểm tra phần quan trọng nhất: logic tạo predicate**
            verify(cb).like(cb.lower(root.get("name")), "%bách khoa%");
            verify(cb).like(cb.lower(root.get("institution")), "%bách khoa%");
            verify(cb).or(namePredicate, institutionPredicate); // Phải có lời gọi OR
            verify(cb).and(any(), any(), eq(orPredicate)); // Và cuối cùng là AND các điều kiện lại với nhau
        }

    }

    @Nested
    @DisplayName("Phương thức getCertificateDetail")
    class GetCertificateDetailTests {
        @Test
        @DisplayName("Thành công với đầy đủ các mối quan hệ")
        void getCertificateDetail_Success_WithAllRelations() {
            CertificateTagEntity tag = new CertificateTagEntity(1, "Cloud", null, null, null, null, null, null);
            SkillEntity skill = new SkillEntity(301, "Java", null, null, null, null, null, 1, null, false);
            UserSkillEntity userSkill = new UserSkillEntity(201, user, skill, true, "Expert", null, null, null, null, null, false, 1, null);
            UserCertificateValidatesUserSkill validationLink = new UserCertificateValidatesUserSkill(1L, certificate, userSkill, null, null, null);

            certificate.setTags(Set.of(tag));
            certificate.setValidatedUserSkills(Set.of(validationLink));

            when(certificateRepo.findByIdAndIsDeletedFalse(certificate.getId())).thenReturn(Optional.of(certificate));
            when(userCertValidatesSkillRepo.findByUserCertificate_Id(certificate.getId())).thenReturn(List.of(validationLink));

            CertificateDTO.CertificateDetail detail = certificateService.getCertificateDetail(certificate.getId());

            assertNotNull(detail);
            assertEquals(1, detail.getValidatedUserSkills().size());
            assertTrue(detail.getValidatedUserSkills().iterator().next().getIsVerified());
        }
    }

    @Nested
    @DisplayName("Phương thức listCertificatesByUserSkill")
    class ListCertificatesByUserSkillTests {
        @Test
        @DisplayName("Thành công với sortBy là 'type'")
        void listCertificatesByUserSkill_SuccessWithTypeSort() {
            Page<CertificateEntity> page = new PageImpl<>(List.of(certificate));
            when(userSkillRepo.findById(anyInt())).thenReturn(Optional.of(new UserSkillEntity()));
            when(certificateRepo.findByUserSkillIdViaValidationLink(anyInt(), any(Pageable.class))).thenReturn(page);

            PaginatedResponse<CertificateDTO.CertificateListItem> response = certificateService.listCertificatesByUserSkill(201, "type", "asc", 0, 10);

            assertNotNull(response);
            assertEquals(1, response.getData().size());
        }
        @Test
        @DisplayName("Thành công với sortBy là 'name'")
        void listCertificatesByUserSkill_SuccessWithNameSort() {
            // Arrange
            Page<CertificateEntity> page = new PageImpl<>(List.of(certificate));
            when(userSkillRepo.findById(anyInt())).thenReturn(Optional.of(new UserSkillEntity()));
            when(certificateRepo.findByUserSkillIdViaValidationLink(anyInt(), any(Pageable.class))).thenReturn(page);

            ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

            // Act
            certificateService.listCertificatesByUserSkill(201, "name", "asc", 0, 10);

            // Assert
            verify(certificateRepo).findByUserSkillIdViaValidationLink(anyInt(), pageableCaptor.capture());
            Pageable capturedPageable = pageableCaptor.getValue();

            assertNotNull(capturedPageable.getSort().getOrderFor("userCertificate.name"),
                    "Phải sắp xếp theo 'userCertificate.name' khi sortBy là 'name'");
        }

    }

    @Nested
    @DisplayName("Phương thức certificateFileUpdater")
    class CertificateFileUpdaterTests {
        @Test
        @DisplayName("certificateFileUpdater_updatesFileUrlSuccessfully - Cập nhật fileUrl thành công")
        void certificateFileUpdater_updatesFileUrlSuccessfully() {
            String newUrl = "http://new-file.url/file.pdf";
            when(certificateRepo.findById(certificate.getId())).thenReturn(Optional.of(certificate));

            BiConsumer<Integer, String> updater = (BiConsumer<Integer, String>) ReflectionTestUtils.getField(certificateService, "certificateFileUpdater");
            assertNotNull(updater);
            updater.accept(certificate.getId(), newUrl);

            ArgumentCaptor<CertificateEntity> captor = ArgumentCaptor.forClass(CertificateEntity.class);
            verify(certificateRepo).save(captor.capture());
            assertEquals(newUrl, captor.getValue().getFileUrl());
        }
    }

    @Nested
    @DisplayName("Phương thức deleteCertificate")
    class DeleteCertificateTests {

        @Test
        @DisplayName("Thành công và đánh dấu chứng chỉ là đã xóa")
        void deleteCertificate_Success() {
            // Arrange
            try (MockedStatic<CommonUtils> mockedUtils = mockStatic(CommonUtils.class)) {
                mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("testuser");
                // Cho phép các phương thức snapshot và append chạy logic thật
                mockedUtils.when(() -> CommonUtils.toCertificateSnapshot(any(CertificateEntity.class))).thenCallRealMethod();
                mockedUtils.when(() -> CommonUtils.appendHistory(any(), any())).thenCallRealMethod();

                when(certificateRepo.findById(certificate.getId())).thenReturn(Optional.of(certificate));

                // Act
                certificateService.deleteCertificate(certificate.getId());

                // Assert
                ArgumentCaptor<CertificateEntity> captor = ArgumentCaptor.forClass(CertificateEntity.class);
                verify(certificateRepo, times(1)).save(captor.capture());
                CertificateEntity savedCert = captor.getValue();

                // Xác minh các kết quả quan trọng
                assertTrue(savedCert.getIsDeleted(), "Trường isDeleted phải là true");
                assertNotNull(savedCert.getUpdatedAt(), "Trường updatedAt không được null");
                assertEquals("testuser", savedCert.getUpdatedBy(), "Trường updatedBy phải được cập nhật");
                // Chỉ cần xác minh rằng lịch sử đã được thêm một bản ghi
                assertEquals(1, savedCert.getHistory().size(), "Phải có một bản ghi lịch sử được thêm vào");
            }
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy Certificate ID")
        void deleteCertificate_ThrowsException_WhenCertificateNotFound() {
            // Arrange
            when(certificateRepo.findById(999)).thenReturn(Optional.empty());

            // Act & Assert
            APIException exception = assertThrows(APIException.class,
                    () -> certificateService.deleteCertificate(999)
            );

            // Lấy message trực tiếp từ enum để so sánh
            assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getMessage(), exception.getMessage());
            assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), exception.getErrorCode());
        }
    }
}