package com.chp.chpers.service;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.ContractsDTO;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.EmployeeContractEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserInfoEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CompanyRepository;
import com.chp.chpers.repository.EmployeeContractRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.impl.ContractServiceImpl;
import com.chp.chpers.util.CommonUtils;
import com.chp.chpers.util.FileLocationHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Kiểm thử cho ContractServiceImpl")
class ContractServiceImplTest {

    @InjectMocks
    private ContractServiceImpl contractService;

    @Mock
    private EmployeeContractRepository contractRepo;
    @Mock
    private UserRepository userRepo;
    @Mock
    private CompanyRepository companyRepo;
    @Mock
    private AsyncFileService asyncFileService;
    @Mock
    private FileLocationHelper fileLocationHelper;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private UserEntity user;
    private CompanyEntity company;
    private EmployeeContractEntity contract;
    private MultipartFile mockFile;

    @BeforeEach
    void setup() {
        user = new UserEntity();
        user.setId(1);
        user.setUsername("testuser");
        user.setUserInfo(new UserInfoEntity());
        user.getUserInfo().setFirstName("John");
        user.getUserInfo().setLastName("Doe");

        company = new CompanyEntity();
        company.setId(101);
        company.setName("Test Company");

        contract = new EmployeeContractEntity();
        contract.setId(1001);
        contract.setUser(user);
        contract.setCompany(company);
        contract.setContractNo("C-001");
        contract.setHistory(CommonUtils.MAPPER.createArrayNode());
        contract.setIsDeleted(false);
        contract.setVersion(1);

        mockFile = new MockMultipartFile("file", "contract.pdf", "application/pdf", "test data".getBytes());

        // Setup BiConsumer for file updater
        BiConsumer<Integer, String> updater = (contractId, fileUrl) -> {
            contractRepo.findById(contractId).ifPresent(c -> {
                c.setFileUrl(fileUrl);
                contractRepo.save(c);
            });
        };
        ReflectionTestUtils.setField(contractService, "contractFileUpdater", updater);
    }

    @Nested
    @DisplayName("Phương thức create")
    class CreateContractTests {
        private ContractsDTO.CreateContractRequest createRequest;

        @BeforeEach
        void setupRequest() {
            createRequest = new ContractsDTO.CreateContractRequest(
                    company.getId(), user.getId(), "C-NEW", (byte) 1,
                    LocalDate.now(), LocalDate.now().plusYears(1), LocalDate.now(), null
            );
        }

        @Test
        @DisplayName("Thành công khi tạo hợp đồng với file upload")
        void create_Success_WithFileUpload() throws IOException {
            // Arrange
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(companyRepo.findById(company.getId())).thenReturn(Optional.of(company));
            when(contractRepo.save(any(EmployeeContractEntity.class))).thenReturn(contract); // Trả về hợp đồng đã có ID
            when(fileLocationHelper.generateDestinationPath(any(), any(), any(), any())).thenReturn("path");
            when(fileLocationHelper.generateNewFileName(any(), any(), any(), any())).thenReturn("new-file.pdf");

            // Act
            Integer newId = contractService.create(createRequest, mockFile);

            // Assert
            assertEquals(contract.getId(), newId);
            verify(asyncFileService).uploadAndAssociateFile(
                    eq(mockFile.getBytes()), eq("new-file.pdf"), eq("application/pdf"),
                    eq("path"), eq(contract.getId()), any()
            );
            verify(eventPublisher).publishEvent(any());
        }

        @Test
        @DisplayName("Thành công khi tạo hợp đồng chỉ với fileUrl")
        void create_Success_WithFileUrlOnly() {
            // Arrange
            ContractsDTO.CreateContractRequest reqWithUrl = new ContractsDTO.CreateContractRequest(
                    company.getId(), user.getId(), "C-URL", (byte) 1,
                    LocalDate.now(), LocalDate.now().plusYears(1), LocalDate.now(), "http://example.com/file.pdf"
            );
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(companyRepo.findById(company.getId())).thenReturn(Optional.of(company));
            when(contractRepo.save(any(EmployeeContractEntity.class))).thenReturn(contract);

            // Act
            contractService.create(reqWithUrl, null);

            // Assert
            ArgumentCaptor<EmployeeContractEntity> captor = ArgumentCaptor.forClass(EmployeeContractEntity.class);
            verify(contractRepo).save(captor.capture());
            assertEquals("http://example.com/file.pdf", captor.getValue().getFileUrl());
            verify(asyncFileService, never()).uploadAndAssociateFile(any(), any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Thất bại khi User không tồn tại")
        void create_ThrowsException_WhenUserNotFound() {
            when(userRepo.findById(999)).thenReturn(Optional.empty());
            ContractsDTO.CreateContractRequest req = new ContractsDTO.CreateContractRequest(101, 999, "C", (byte)1, null, null, null, null);
            assertThrows(APIException.class, () -> contractService.create(req, mockFile));
        }

        @Test
        @DisplayName("Thất bại khi Company không tồn tại")
        void create_ThrowsException_WhenCompanyNotFound() {
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(companyRepo.findById(999)).thenReturn(Optional.empty());
            ContractsDTO.CreateContractRequest req = new ContractsDTO.CreateContractRequest(999, user.getId(), "C", (byte)1, null, null, null, null);
            assertThrows(APIException.class, () -> contractService.create(req, mockFile));
        }
    }

    @Nested
    @DisplayName("Phương thức update")
    class UpdateContractTests {
        private ContractsDTO.UpdateContractRequest updateRequest;

        @BeforeEach
        void setupRequest() {
            updateRequest = new ContractsDTO.UpdateContractRequest(
                    contract.getId(), company.getId(), "C-UPDATED", (byte) 2,
                    LocalDate.now(), LocalDate.now().plusYears(2), LocalDate.now(), "http://new-url.com"
            );
        }

        @Test
        @DisplayName("Thành công khi cập nhật hợp đồng và có file mới")
        void update_Success_WithNewFile() {
            // Arrange
            try (MockedStatic<CommonUtils> mockedUtils = mockStatic(CommonUtils.class)) {
                mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
                mockedUtils.when(() -> CommonUtils.toContractSnapshot(any())).thenCallRealMethod();
                mockedUtils.when(() -> CommonUtils.appendHistory(any(), any())).thenCallRealMethod();

                when(contractRepo.findById(contract.getId())).thenReturn(Optional.of(contract));
                when(companyRepo.findById(company.getId())).thenReturn(Optional.of(company));

                // Act
                contractService.update(updateRequest, mockFile);

                // Assert
                ArgumentCaptor<EmployeeContractEntity> captor = ArgumentCaptor.forClass(EmployeeContractEntity.class);
                verify(contractRepo).save(captor.capture());
                assertEquals("C-UPDATED", captor.getValue().getContractNo());
                assertFalse(captor.getValue().getHistory().isEmpty());
                verify(asyncFileService).uploadAndAssociateFile(any(), any(), any(), any(), any(), any());
                verify(eventPublisher).publishEvent(any());
            }
        }

        @Test
        @DisplayName("Thành công khi cập nhật và không có file mới (chỉ có URL)")
        void update_Success_WithoutNewFile() {
            // Arrange
            when(contractRepo.findById(contract.getId())).thenReturn(Optional.of(contract));
            when(companyRepo.findById(company.getId())).thenReturn(Optional.of(company));

            // Act
            contractService.update(updateRequest, null);

            // Assert
            ArgumentCaptor<EmployeeContractEntity> captor = ArgumentCaptor.forClass(EmployeeContractEntity.class);
            verify(contractRepo).save(captor.capture());
            assertEquals("http://new-url.com", captor.getValue().getFileUrl());
            verify(asyncFileService, never()).uploadAndAssociateFile(any(), any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Thất bại khi không tìm thấy hợp đồng")
        void update_ThrowsException_WhenContractNotFound() {
            when(contractRepo.findById(999)).thenReturn(Optional.empty());
            ContractsDTO.UpdateContractRequest req = new ContractsDTO.UpdateContractRequest(999, 1, "C", (byte)1, null, null, null, null);
            assertThrows(APIException.class, () -> contractService.update(req, mockFile));
        }
    }

    @Nested
    @DisplayName("Phương thức listByUser (phân trang)")
    class ListByUserPaginatedTests {

        @Test
        @DisplayName("Thành công khi có searchTerm")
        void listByUser_Paginated_WithSearchTerm_Success() {
            // Arrange
            Page<EmployeeContractEntity> page = new PageImpl<>(List.of(contract));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(contractRepo.findByUser_IdAndIsDeletedFalseAndContractNoContainingIgnoreCase(eq(user.getId()), eq("C-001"), any(Pageable.class)))
                    .thenReturn(page);

            // Act
            PaginatedResponse<ContractsDTO.ContractListItem> response = contractService.listByUser(user.getId(), "C-001", 0, 10, "effectiveDate", "desc");

            // Assert
            assertNotNull(response);
            assertEquals(1, response.getData().size());
            verify(contractRepo, never()).findByUser_IdAndIsDeletedFalse(anyInt(), any(Pageable.class));
        }

        @Test
        @DisplayName("Thành công khi không có searchTerm")
        void listByUser_Paginated_WithoutSearchTerm_Success() {
            // Arrange
            Page<EmployeeContractEntity> page = new PageImpl<>(List.of(contract));
            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
            when(contractRepo.findByUser_IdAndIsDeletedFalse(eq(user.getId()), any(Pageable.class))).thenReturn(page);

            // Act
            PaginatedResponse<ContractsDTO.ContractListItem> response = contractService.listByUser(user.getId(), null, 0, 10, "effectiveDate", "desc");

            // Assert
            assertNotNull(response);
            assertEquals(1, response.getData().size());
            verify(contractRepo, never()).findByUser_IdAndIsDeletedFalseAndContractNoContainingIgnoreCase(anyInt(), anyString(), any(Pageable.class));
        }
    }

    @Nested
    @DisplayName("Các phương thức khác")
    class OtherMethodsTests {

        @Test
        @DisplayName("disable - Thành công")
        void disable_Success() {
            when(contractRepo.findById(contract.getId())).thenReturn(Optional.of(contract));
            contractService.disable(contract.getId());
            ArgumentCaptor<EmployeeContractEntity> captor = ArgumentCaptor.forClass(EmployeeContractEntity.class);
            verify(contractRepo).save(captor.capture());
            assertTrue(captor.getValue().getIsDeleted());
        }

        @Test
        @DisplayName("getDetail - Thành công")
        void getDetail_Success() {
            when(contractRepo.findById(contract.getId())).thenReturn(Optional.of(contract));
            ContractsDTO.ContractDetail detail = contractService.getDetail(contract.getId());
            assertNotNull(detail);
            assertEquals("John Doe", detail.userFullName());
        }

        @Test
        @DisplayName("getDetail - Thất bại khi hợp đồng đã bị xóa")
        void getDetail_ThrowsException_WhenDeleted() {
            contract.setIsDeleted(true);
            when(contractRepo.findById(contract.getId())).thenReturn(Optional.of(contract));
            assertThrows(APIException.class, () -> contractService.getDetail(contract.getId()));
        }

        @Test
        @DisplayName("listByUser (không phân trang) - Thành công")
        void listByUser_NonPaginated_Success() {
            when(contractRepo.findByUser_IdAndIsDeletedFalse(user.getId())).thenReturn(List.of(contract));
            ContractsDTO.ContractListResponse response = contractService.listByUser(user.getId());
            assertNotNull(response);
            assertEquals(1, response.contracts().size());
        }
    }
}