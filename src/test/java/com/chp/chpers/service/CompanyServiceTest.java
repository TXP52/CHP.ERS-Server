//package com.chp.chpers.service;
//
//import com.chp.chpers.common.constant.ErrorEnum;
//import com.chp.chpers.common.exception.APIException;
//import com.chp.chpers.dto.CompanyDTO;
//import com.chp.chpers.entity.CompanyEntity;
//import com.chp.chpers.entity.UserEntity;
//import com.chp.chpers.repository.CompanyRepository;
//import com.chp.chpers.repository.UserRepository;
//import com.chp.chpers.service.impl.CompanyServiceImpl;
//import jakarta.validation.ConstraintViolation;
//import jakarta.validation.Validation;
//import jakarta.validation.Validator;
//import jakarta.validation.ValidatorFactory;
//import org.junit.jupiter.api.Assertions;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.Mockito;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.modelmapper.ModelMapper;
//
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Optional;
//import java.util.Set;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.ArgumentMatchers.eq;
//import static org.mockito.Mockito.*;
//
//@ExtendWith(MockitoExtension.class)
//class CompanyServiceTest {
//    @InjectMocks
//    private CompanyServiceImpl companyService;
//
//    @Mock
//    private CompanyRepository companyRepository;
//
//    @Mock
//    private UserRepository userRepository;
//
//    private CompanyDTO.CreateCompanyRequest createRequest;
//    private CompanyEntity existingCompany;
//    private UserEntity director;
//
//    @BeforeEach
//    void setup() {
//        director = new UserEntity();
//        director.setId(1);
//
//        createRequest = new CompanyDTO.CreateCompanyRequest(
//                director.getId(),
//                "Test Company",
//                "TAX12345",
//                "123 Test Street",
//                "0123456789",
//                "test@company.com",
//                "logo.png",
//                "Jane Doe",
//                LocalDate.of(2020, 1, 1),
//                "IT",
//                "https://testcompany.com"
//        );
//
//        existingCompany = new CompanyEntity();
//        existingCompany.setId(1);
//        existingCompany.setIsDeleted(false);
//    }
//
//    // --- Test: Create Company Successfully ---
//    @Test
//    void testCreateCompany_success() {
//        System.out.println("Running test: testCreateCompany_success");
//
//        when(userRepository.findById(director.getId())).thenReturn(Optional.of(director));
//        when(companyRepository.save(any(CompanyEntity.class))).thenAnswer(invocation -> {
//            CompanyEntity saved = invocation.getArgument(0);
//            saved.setId(100); // simulate generated ID
//            return saved;
//        });
//
//        Integer result = companyService.createCompany(createRequest);
//        assertNotNull(result);
//        assertEquals(100, result);
//        verify(companyRepository, times(1)).save(any(CompanyEntity.class));
//        System.out.println("Company created successfully with ID: " + result);
//    }
//
//    // --- Test: Disable Company Successfully ---
//    @Test
//    void testDisableCompany_success() {
//        System.out.println("Running test: testDisableCompany_success");
//
//        when(companyRepository.findByIdAndIsDeletedFalse(1)).thenReturn(existingCompany);
//
//        companyService.disableCompany(1);
//
//        assertTrue(existingCompany.getIsDeleted());
//        verify(companyRepository).save(existingCompany);
//        System.out.println("Company with ID 1 disabled successfully.");
//    }
//
//    // --- Test: Disable Company Fails (Not Found) ---
//    @Test
//    void testDisableCompany_notFound_throwsAPIException() {
//        System.out.println("Running test: testDisableCompany_notFound_throwsAPIException");
//
//        when(companyRepository.findByIdAndIsDeletedFalse(999)).thenReturn(null);
//
//        APIException exception = assertThrows(APIException.class, () -> companyService.disableCompany(999));
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND, exception.getErrorCode());
//        assertTrue(exception.getMessage().contains("Không tìm thấy công ty với id"));
//        System.out.println("APIException thrown as expected for non-existent company.");
//    }
//
//    // --- Test: Get Company Detail success ---
//    @Test
//    void testGetCompanyDetail_success() {
//        System.out.println("Running test: testGetCompanyDetail_success");
//
//        // Setup mock company with director
//        UserEntity director = new UserEntity();
//        director.setId(1);
//        director.setUsername("John Doe");
//        director.setAvatarUrl("avatar.jpg");
//
//        UserEntity userInfo = new UserEntity();
//        userInfo.setUsername("John Doe");
//
//        CompanyEntity company = new CompanyEntity();
//        company.setId(1);
//        company.setName("Test Co");
//        company.setTaxCode("TAX001");
//        company.setIndustry("Tech");
//        company.setAddress("123 Street");
//        company.setPhone("0123456789");
//        company.setEmail("info@testco.com");
//        company.setLogo("logo.png");
//        company.setRepresentativeName("John Doe");
//        company.setEstablishedDate(LocalDate.of(2020, 1, 1));
//        company.setWebsite("https://testco.com");
//        company.setDirector(director);
//        company.setIsDeleted(false);
//
//        when(companyRepository.findByIdAndIsDeletedFalse(1)).thenReturn(company);
//
//        var result = companyService.getCompanyDetail(1);
//
//        assertNotNull(result);
//        assertEquals("Test Co", result.name());
//        assertEquals("TAX001", result.taxCode());
//        assertEquals("John Doe", result.representativeName());
//        assertEquals("John Doe", result.director().fullName());
//        System.out.println("Company detail fetched successfully.");
//    }
//
//    @Test
//    void testGetCompanyDetail_notFound_throwsAPIException() {
//        System.out.println("Running test: testGetCompanyDetail_notFound_throwsAPIException");
//
//        when(companyRepository.findByIdAndIsDeletedFalse(999)).thenReturn(null);
//
//        APIException exception = assertThrows(APIException.class,
//                () -> companyService.getCompanyDetail(999));
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND, exception.getErrorCode());
//        assertTrue(exception.getMessage().contains("Không tìm thấy công ty với id"));
//        System.out.println("APIException thrown as expected for non-existent company.");
//    }
//
//    // --- Test: List Companies Success ---
//    @Test
//    void testListCompanies_success() {
//        System.out.println("Running test: testListCompanies_success");
//
//        // Arrange
//        CompanyEntity company1 = new CompanyEntity();
//        company1.setId(1);
//        company1.setName("Company A");
//        company1.setTaxCode("TAXA");
//        company1.setIndustry("Tech");
//        company1.setIsDeleted(false);
//
//        CompanyEntity company2 = new CompanyEntity();
//        company2.setId(2);
//        company2.setName("Company B");
//        company2.setTaxCode("TAXB");
//        company2.setIndustry("Finance");
//        company2.setIsDeleted(false);
//
//        List<CompanyEntity> mockCompanies = List.of(company1, company2);
//        when(companyRepository.findByIsDeletedFalse()).thenReturn(mockCompanies);
//
//        // Act
//        CompanyDTO.ListCompanyResponse response = companyService.listCompanies();
//
//        // Assert
//        assertNotNull(response);
//        assertNotNull(response.companies());
//        assertEquals(2, response.companies().size());
//
//        CompanyDTO.ListCompanyItem item1 = response.companies().get(0);
//        assertEquals(company1.getId(), item1.id());
//        assertEquals(company1.getName(), item1.name());
//        assertEquals(company1.getTaxCode(), item1.taxCode());
//        assertEquals(company1.getIndustry(), item1.industry());
//
//        CompanyDTO.ListCompanyItem item2 = response.companies().get(1);
//        assertEquals(company2.getId(), item2.id());
//        assertEquals(company2.getName(), item2.name());
//        assertEquals(company2.getTaxCode(), item2.taxCode());
//        assertEquals(company2.getIndustry(), item2.industry());
//
//        verify(companyRepository, times(1)).findByIsDeletedFalse();
//        System.out.println("List of companies fetched successfully.");
//    }
//
//    // --- Test: Update Company Successfully ---
//    @Test
//    void testUpdateCompany_success() {
//        System.out.println("Running test: testUpdateCompany_success");
//
//        // Arrange
//        Integer companyId = 1;
//        Integer directorId = 2;
//        UserEntity newDirector = new UserEntity();
//        newDirector.setId(directorId);
//
//        CompanyDTO.UpdateCompanyRequest updateRequest = new CompanyDTO.UpdateCompanyRequest(
//                directorId,
//                "Updated Company Name",
//                "TAX_UPDATED",
//                "456 Updated St",
//                "0987654321",
//                "updated@company.com",
//                "updated_logo.png",
//                "John Smith",
//                LocalDate.of(2021, 1, 1),
//                "Consulting",
//                "https://updatedcompany.com"
//        );
//
//        // Mock existing company
//        CompanyEntity companyToUpdate = new CompanyEntity();
//        companyToUpdate.setId(companyId);
//        companyToUpdate.setName("Old Company Name");
//        companyToUpdate.setTaxCode("TAX_OLD");
//        companyToUpdate.setIsDeleted(false);
//        companyToUpdate.setHistory(com.chp.chpers.util.CommonUtils.MAPPER.createArrayNode()); // Initialize history
//
//        when(companyRepository.findByIdAndIsDeletedFalse(companyId)).thenReturn(companyToUpdate);
//        when(userRepository.findById(directorId)).thenReturn(Optional.of(newDirector));
//        when(companyRepository.save(any(CompanyEntity.class))).thenReturn(companyToUpdate); // or return a new updated entity
//
//        // Act
//        companyService.updateCompany(companyId, updateRequest);
//
//        // Assert
//        verify(companyRepository).findByIdAndIsDeletedFalse(companyId);
//        verify(userRepository).findById(directorId);
//        verify(companyRepository).save(companyToUpdate);
//
//        assertEquals(updateRequest.name(), companyToUpdate.getName());
//        assertEquals(updateRequest.taxCode(), companyToUpdate.getTaxCode());
//        assertEquals(updateRequest.address(), companyToUpdate.getAddress());
//        assertEquals(updateRequest.phone(), companyToUpdate.getPhone());
//        assertEquals(updateRequest.email(), companyToUpdate.getEmail());
//        assertEquals(updateRequest.logo(), companyToUpdate.getLogo());
//        assertEquals(updateRequest.representativeName(), companyToUpdate.getRepresentativeName());
//        assertEquals(updateRequest.establishedDate(), companyToUpdate.getEstablishedDate());
//        assertEquals(updateRequest.industry(), companyToUpdate.getIndustry());
//        assertEquals(updateRequest.website(), companyToUpdate.getWebsite());
//        assertEquals(newDirector, companyToUpdate.getDirector());
//        assertNotNull(companyToUpdate.getUpdatedAt());
//        assertNotNull(companyToUpdate.getUpdatedBy()); // Assuming CommonUtils.getCurrentUserName() works or is mocked
//        assertFalse(companyToUpdate.getHistory().isEmpty()); // Check if history was updated
//
//        System.out.println("Company with ID " + companyId + " updated successfully.");
//    }
//
//    // --- Test: Update Company Fails (Company Not Found) ---
//    @Test
//    void testUpdateCompany_companyNotFound_throwsAPIException() {
//        System.out.println("Running test: testUpdateCompany_companyNotFound_throwsAPIException");
//
//        // Arrange
//        Integer companyId = 999; // Non-existent company
//        CompanyDTO.UpdateCompanyRequest updateRequest = new CompanyDTO.UpdateCompanyRequest(
//                1, "Updated Name", "TAX_UPDATED", "Addr", "Phone", "email", "logo", "Rep", LocalDate.now(), "Industry", "web"
//        );
//
//        when(companyRepository.findByIdAndIsDeletedFalse(companyId)).thenReturn(null);
//
//        // Act & Assert
//        APIException exception = assertThrows(APIException.class, () -> {
//            companyService.updateCompany(companyId, updateRequest);
//        });
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND, exception.getErrorCode());
//        assertTrue(exception.getMessage().contains("Không tìm thấy công ty với id: " + companyId));
//        verify(companyRepository).findByIdAndIsDeletedFalse(companyId);
//        verify(userRepository, never()).findById(anyInt());
//        verify(companyRepository, never()).save(any(CompanyEntity.class));
//        System.out.println("APIException thrown as expected for non-existent company ID: " + companyId);
//    }
//
//    // --- Test: Update Company Fails (Director Not Found) ---
//    @Test
//    void testUpdateCompany_directorNotFound_throwsAPIException() {
//        System.out.println("Running test: testUpdateCompany_directorNotFound_throwsAPIException");
//
//        // Arrange
//        Integer companyId = 1;
//        Integer nonExistentDirectorId = 998; // Non-existent director
//
//        CompanyDTO.UpdateCompanyRequest updateRequest = new CompanyDTO.UpdateCompanyRequest(
//                nonExistentDirectorId,
//                "Updated Company Name",
//                "TAX_UPDATED",
//                "456 Updated St",
//                "0987654321",
//                "updated@company.com",
//                "updated_logo.png",
//                "John Smith",
//                LocalDate.of(2021, 1, 1),
//                "Consulting",
//                "https://updatedcompany.com"
//        );
//
//        CompanyEntity existingCompany = new CompanyEntity();
//        existingCompany.setId(companyId);
//        existingCompany.setIsDeleted(false);
//
//        when(companyRepository.findByIdAndIsDeletedFalse(companyId)).thenReturn(existingCompany);
//        when(userRepository.findById(nonExistentDirectorId)).thenReturn(Optional.empty());
//
//        // Act & Assert
//        APIException exception = assertThrows(APIException.class, () -> {
//            companyService.updateCompany(companyId, updateRequest);
//        });
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND, exception.getErrorCode());
//        assertTrue(exception.getMessage().contains("Không tìm thấy directorId: " + nonExistentDirectorId));
//        verify(companyRepository).findByIdAndIsDeletedFalse(companyId);
//        verify(userRepository).findById(nonExistentDirectorId);
//        verify(companyRepository, never()).save(any(CompanyEntity.class));
//        System.out.println("APIException thrown as expected for non-existent director ID: " + nonExistentDirectorId);
//    }
//}
