//package com.chp.chpers.service;
//
//import com.chp.chpers.common.constant.ContractTypeEnum;
//import com.chp.chpers.common.event.cache.UserContextChangedEvent;
//import com.chp.chpers.common.event.user.ContractCreatedEvent;
//import com.chp.chpers.dto.CompanyDTO;
//import com.chp.chpers.dto.UsersDTO;
//import org.junit.jupiter.api.Nested;
//import org.springframework.data.jpa.domain.Specification;
//import com.chp.chpers.common.constant.ErrorEnum;
//import com.chp.chpers.common.exception.APIException;
//import com.chp.chpers.dto.ContractsDTO;
//import com.chp.chpers.entity.CompanyEntity;
//import com.chp.chpers.entity.EmployeeContractEntity;
//import com.chp.chpers.entity.UserEntity;
//import com.chp.chpers.entity.UserInfoEntity;
//import com.chp.chpers.model.PaginatedResponse;
//import com.chp.chpers.repository.CompanyRepository;
//import com.chp.chpers.repository.EmployeeContractRepository;
//import com.chp.chpers.repository.UserRepository;
//import com.chp.chpers.service.impl.ContractServiceImpl;
//import com.chp.chpers.util.CommonUtils;
//import com.chp.chpers.util.FileLocationHelper;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.*;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.context.ApplicationEventPublisher;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.PageImpl;
//import org.springframework.data.domain.Pageable;
//import org.springframework.mock.web.MockMultipartFile;
//import org.springframework.test.util.ReflectionTestUtils;
//import org.springframework.web.multipart.MultipartFile;
//import com.chp.chpers.common.util.CommonUtil;
//
//import java.io.IOException;
//import java.time.LocalDate;
//import java.util.Collections;
//import java.util.List;
//import java.util.Optional;
//import java.util.function.BiConsumer;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.ArgumentMatchers.anyInt;
//import static org.mockito.Mockito.*;
//
//@ExtendWith(MockitoExtension.class)
//@DisplayName("Kiểm thử cho ContractServiceImpl")
//class ContractServiceImplTest {
//
//    @InjectMocks
//    private ContractServiceImpl contractService;
//
//    @Mock
//    private EmployeeContractRepository contractRepo;
//    @Mock
//    private UserRepository userRepo;
//    @Mock
//    private CompanyRepository companyRepo;
//    @Mock
//    private AsyncFileService asyncFileService;
//    @Mock
//    private FileLocationHelper fileLocationHelper;
//    @Mock
//    private ApplicationEventPublisher eventPublisher;
//
//    private UserEntity user;
//    private CompanyEntity company;
//    private EmployeeContractEntity contract;
//    private MultipartFile mockFile;
//
//    @BeforeEach
//    void setup() {
//        user = new UserEntity();
//        user.setId(1);
//        user.setUsername("testuser");
//        user.setUserInfo(new UserInfoEntity());
//        user.getUserInfo().setFirstName("John");
//        user.getUserInfo().setLastName("Doe");
//
//        company = new CompanyEntity();
//        company.setId(101);
//        company.setName("Test Company");
//
//        contract = new EmployeeContractEntity();
//        contract.setId(1001);
//        contract.setUser(user);
//        contract.setCompany(company);
//        contract.setContractNo("C-001");
//        contract.setContractType(ContractTypeEnum.OFFICIAL);
//        contract.setHistory(CommonUtils.MAPPER.createArrayNode());
//        contract.setIsDeleted(false);
//        contract.setVersion(1);
//
//        mockFile = new MockMultipartFile("file", "contract.pdf", "application/pdf", "test data".getBytes());
//
//        BiConsumer<Integer, String> updater = (contractId, fileUrl) -> {
//            contractRepo.findById(contractId).ifPresent(c -> {
//                c.setFileUrl(fileUrl);
//                contractRepo.save(c);
//            });
//        };
//        ReflectionTestUtils.setField(contractService, "contractFileUpdater", updater);
//    }
//
//    @Nested
//    @DisplayName("Phương thức create")
//    class CreateContractTests {
//        private ContractsDTO.CreateContractRequest createRequest;
//
//        @BeforeEach
//        void setupRequest() {
//            createRequest = new ContractsDTO.CreateContractRequest(
//                    company.getId(), user.getId(), "C-NEW", ContractTypeEnum.PROBATION,
//                    LocalDate.now(), LocalDate.now().plusYears(1), LocalDate.now(), null
//            );
//        }
//
//        @Test
//        @DisplayName("Thành công khi tạo hợp đồng với file upload")
//        void create_Success_WithFileUpload() throws IOException {
//            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
//            when(companyRepo.findById(company.getId())).thenReturn(Optional.of(company));
//            when(contractRepo.save(any(EmployeeContractEntity.class))).thenReturn(contract);
//            when(fileLocationHelper.generateDestinationPath(any(), any(), any(), any())).thenReturn("path");
//            when(fileLocationHelper.generateNewFileName(any(), any(), any(), any())).thenReturn("new-file.pdf");
//
//            Integer newId = contractService.create(createRequest, mockFile);
//
//            assertEquals(contract.getId(), newId);
//            verify(asyncFileService).uploadAndAssociateFile(
//                    eq(mockFile.getBytes()), eq("new-file.pdf"), eq("application/pdf"),
//                    eq("path"), eq(contract.getId()), any()
//            );
//            verify(eventPublisher).publishEvent(any(UserContextChangedEvent.class));
//            verify(eventPublisher).publishEvent(any(ContractCreatedEvent.class));
//        }
//
//        @Test
//        @DisplayName("Thành công khi tạo hợp đồng chỉ với fileUrl")
//        void create_Success_WithFileUrlOnly() {
//            ContractsDTO.CreateContractRequest reqWithUrl = new ContractsDTO.CreateContractRequest(
//                    company.getId(), user.getId(), "C-URL", ContractTypeEnum.OFFICIAL,
//                    LocalDate.now(), LocalDate.now().plusYears(1), LocalDate.now(), "http://example.com/file.pdf"
//            );
//            when(userRepo.findById(user.getId())).thenReturn(Optional.of(user));
//            when(companyRepo.findById(company.getId())).thenReturn(Optional.of(company));
//            when(contractRepo.save(any(EmployeeContractEntity.class))).thenReturn(contract);
//
//            contractService.create(reqWithUrl, null);
//
//            ArgumentCaptor<EmployeeContractEntity> captor = ArgumentCaptor.forClass(EmployeeContractEntity.class);
//            verify(contractRepo).save(captor.capture());
//            assertEquals("http://example.com/file.pdf", captor.getValue().getFileUrl());
//            verify(asyncFileService, never()).uploadAndAssociateFile(any(), any(), any(), any(), any(), any());
//        }
//
//        @Test
//        @DisplayName("Thất bại khi User không tồn tại")
//        void create_ThrowsException_WhenUserNotFound() {
//            when(userRepo.findById(999)).thenReturn(Optional.empty());
//            ContractsDTO.CreateContractRequest req = new ContractsDTO.CreateContractRequest(101, 999, "C", ContractTypeEnum.PART_TIME, null, null, null, null);
//            APIException ex = assertThrows(APIException.class, () -> contractService.create(req, mockFile));
//            assertEquals(ErrorEnum.RESOURCE_NOT_FOUND, ex.getErrorCode());
//        }
//    }
//
//    @Nested
//    @DisplayName("Phương thức searchAllContracts (Quản lý)")
//    class SearchAllContractsTests {
//
//        @Test
//        @DisplayName("Thành công và trả về dữ liệu DTO đã được nâng cấp")
//        void searchAllContracts_Success_ReturnsEnrichedDTO() {
//            try (MockedStatic<CommonUtil> mockedCommonUtil = mockStatic(CommonUtil.class)) {
//                mockedCommonUtil.when(() -> CommonUtil.generateFullName(any())).thenReturn("John Doe");
//
//                Page<EmployeeContractEntity> page = new PageImpl<>(List.of(contract));
//                when(contractRepo.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
//
//                PaginatedResponse<ContractsDTO.ContractManagementListItem> response = contractService.searchAllContracts(
//                        null, null, null, null, null, 0, 10, "effectiveDate", "desc"
//                );
//
//                assertNotNull(response);
//                assertEquals(1, response.getData().size());
//                ContractsDTO.ContractManagementListItem item = response.getData().get(0);
//                assertEquals(contract.getId(), item.contractId());
//                assertNotNull(item.user());
//                assertEquals(user.getId(), item.user().userId());
//                assertEquals("John Doe", item.user().fullName());
//                assertNotNull(item.company());
//                assertEquals(company.getId(), item.company().id());
//            }
//        }
//
//        @Test
//        @DisplayName("Lọc theo trạng thái 'active' thành công")
//        void searchAllContracts_FilterByStatusActive_Success() {
//            when(contractRepo.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());
//
//            contractService.searchAllContracts(null, null, null, "active", null, 0, 10, "id", "asc");
//
//            ArgumentCaptor<Specification<EmployeeContractEntity>> specCaptor = ArgumentCaptor.forClass(Specification.class);
//            verify(contractRepo).findAll(specCaptor.capture(), any(Pageable.class));
//            // (Kiểm tra sâu hơn vào logic của specification nếu cần)
//            assertNotNull(specCaptor.getValue());
//        }
//
//        @Test
//        @DisplayName("Lọc theo trạng thái 'expired' thành công")
//        void searchAllContracts_FilterByStatusExpired_Success() {
//            when(contractRepo.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());
//
//            contractService.searchAllContracts(null, null, null, "expired", null, 0, 10, "id", "asc");
//
//            ArgumentCaptor<Specification<EmployeeContractEntity>> specCaptor = ArgumentCaptor.forClass(Specification.class);
//            verify(contractRepo).findAll(specCaptor.capture(), any(Pageable.class));
//            assertNotNull(specCaptor.getValue());
//        }
//    }
//
//    @Nested
//    @DisplayName("Các phương thức khác")
//    class OtherMethodsTests {
//
//        @Test
//        @DisplayName("disable - Thành công")
//        void disable_Success() {
//            when(contractRepo.findById(contract.getId())).thenReturn(Optional.of(contract));
//            contractService.disable(contract.getId());
//            ArgumentCaptor<EmployeeContractEntity> captor = ArgumentCaptor.forClass(EmployeeContractEntity.class);
//            verify(contractRepo).save(captor.capture());
//            assertTrue(captor.getValue().getIsDeleted());
//        }
//
//        @Test
//        @DisplayName("getDetail - Thành công")
//        void getDetail_Success() {
//            try (MockedStatic<CommonUtil> mockedCommonUtil = mockStatic(CommonUtil.class)) {
//                mockedCommonUtil.when(() -> CommonUtil.generateFullName(any())).thenReturn("John Doe");
//                when(contractRepo.findById(contract.getId())).thenReturn(Optional.of(contract));
//                ContractsDTO.ContractDetail detail = contractService.getDetail(contract.getId());
//                assertNotNull(detail);
//                assertEquals("John Doe", detail.userFullName());
//                assertEquals(ContractTypeEnum.OFFICIAL, detail.contractType());
//            }
//        }
//    }
//}