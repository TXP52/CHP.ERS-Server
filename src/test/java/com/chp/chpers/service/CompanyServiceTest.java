package com.chp.chpers.service;

import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.CompanyRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.impl.CompanyServiceImpl;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompanyServiceTest {

    @InjectMocks
    private CompanyServiceImpl companyService;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private ModelMapper modelMapper;

    private CompanyDTO.CreateCompanyRequest request;
    private CompanyEntity companyEntity;

    @BeforeEach
    void setup() {

        request = new CompanyDTO.CreateCompanyRequest(
                1,
                "Test Company",
                "123456789",
                "123 Main St",
                "0123456789",
                "test@example.com",
                "logo.png",
                "John Doe",
                LocalDate.of(2020, 1, 1),
                "IT",
                "https://test.com"
        );
        companyEntity = new CompanyEntity();
        companyEntity.setId(1);
        companyEntity.setName("Test Company");
    }

    //Kiểm tra việc tạo công ty thành công
    @Test
    void testCreateCompany_success() {
        // Arrange
        UserEntity director = new UserEntity();
        director.setId(request.directorId());

        // Mock userRepo to return director
        when(companyRepository.save(any(CompanyEntity.class))).thenAnswer(invocation -> {
            CompanyEntity saved = invocation.getArgument(0);
            saved.setId(100); // Simulate DB generated ID
            return saved;
        });

        // Mock userRepo to return director
        com.chp.chpers.repository.UserRepository userRepo = Mockito.mock(com.chp.chpers.repository.UserRepository.class);
        companyService = new CompanyServiceImpl(companyRepository, userRepo);

        when(userRepo.findById(request.directorId())).thenReturn(java.util.Optional.of(director));

        // Act
        Integer companyId = companyService.createCompany(request);

        // Assert
        assertNotNull(companyId);
        assertEquals(100, companyId);

        verify(companyRepository).save(any(CompanyEntity.class));
        verify(userRepo).findById(request.directorId());
    }
}

class CompanyServiceTest_Validation {

    private Validator validator;

    @BeforeEach
    void setupValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void testCreateCompany_missingName_shouldFailValidation() {
        // Arrange: name is blank
        CompanyDTO.CreateCompanyRequest request = new CompanyDTO.CreateCompanyRequest(
                1,
                "",
                "123456789",
                "123 Main St",
                "0123456789",
                "test@example.com",
                "logo.png",
                "John Doe",
                LocalDate.of(2020, 1, 1),
                "IT",
                "https://test.com"
        );

        // Act
        Set<ConstraintViolation<CompanyDTO.CreateCompanyRequest>> violations = validator.validate(request);

        // Print all validation error messages to the console
        violations.forEach(v -> System.out.println(
                "Property: " + v.getPropertyPath() + ", Message: " + v.getMessage()
        ));

        // Assert: should contain the message from CompanyDTO
        assertTrue(
                violations.stream().anyMatch(
                        v -> v.getPropertyPath().toString().equals("name")
                                && v.getMessage().equals("Tên công ty không được để trống")
                ),
                "Expected validation message for missing name"
        );
    }
}
