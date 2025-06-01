package com.chp.chpers.service;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.EmployeeContractEntityRepository;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceImplTest {

    @InjectMocks
    private UserServiceImpl userService;

    @Mock
    private UserEntityRepository userRepository;

    @Mock
    private EmployeeContractEntityRepository employeeContractRepository;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void getUserDetail_shouldReturnUserDTO_whenUserExists() {
        Integer userId = 1;
        UserEntity user = new UserEntity();
        user.setId(userId);
        user.setUsername("jdoe");
        user.setEmail("jdoe@example.com");

        RoleEntity role = new RoleEntity();
        role.setName("Admin");
        user.setRoles(Set.of(role));

        UserInfoEntity info = new UserInfoEntity();
        info.setFirstName("John");
        info.setLastName("Doe");
        info.setAddress("123 Street");
        info.setPhone("0123456789");
        info.setDateOfBirth(LocalDate.of(1990, 1, 1));
        info.setIdentification("123456789");
        info.setIdentificationIssueDate(LocalDate.of(2010, 1, 1));
        info.setIdentificationIssuePlace("City");
        info.setIdentificationExpiryDate(LocalDate.of(2030, 1, 1));
        info.setInsuranceId("INS123");
        info.setTaxId("TAX123");
        info.setGender(true);
        info.setUpdatedAt(LocalDateTime.now());
        info.setUpdatedBy("admin");
        info.setUser(user);
        user.setUserInfo(info);

        EmployeeContractEntity contract = new EmployeeContractEntity();
        contract.setContractNo("HD001");
        contract.setEffectiveDate(LocalDate.now());
        contract.setExpiryDate(LocalDate.now().plusYears(1));
        contract.setSignBy("Manager");
        contract.setBasicSalary(BigDecimal.valueOf(1000));
        contract.setFileUrl("http://file.pdf");
        contract.setUser(user);
        user.setEmployeeContracts(Set.of(contract));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(employeeContractRepository.findByUser(user)).thenReturn(Optional.of(contract));
        UsersDTO.UserDTO result = userService.getUserDetail(userId);

        assertEquals("jdoe", result.username());
        assertFalse(result.roles().isEmpty(), "Roles should not be empty");
        assertTrue(result.roles().stream().anyMatch(r -> "Admin".equals(r.roleName())),
                "Should contain role named 'Admin'");
        assertEquals("John", result.userInfo().firstName());
        assertEquals("HD001", result.contracts().iterator().next().contractNo());
    }

    @Test
    void getUserDetail_shouldThrowException_whenUserNotFound() {
        Integer userId = 999;
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        APIException ex = assertThrows(APIException.class, () -> userService.getUserDetail(userId));
        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
    }

    @Test
    void getUserList_shouldReturnPaginatedList() {
        UserEntity user = new UserEntity();
        user.setId(1);
        user.setUsername("jdoe");
        user.setEmail("jdoe@example.com");

        RoleEntity role = new RoleEntity();
        role.setName("Admin");
        user.setRoles(Set.of(role));

        DepartmentEntity dept = new DepartmentEntity();
        dept.setName("IT");
        user.setDepartment(dept);

        CompanyEntity company = new CompanyEntity();
        company.setName("CHP");
        user.setDirectedCompanies(Set.of(company));

        UserInfoEntity info = new UserInfoEntity();
        info.setFirstName("John");
        info.setLastName("Doe");
        user.setUserInfo(info);

        Page<UserEntity> page = new PageImpl<>(List.of(user));
        when(userRepository.findAll(any(Pageable.class))).thenReturn(page);
        when(userRepository.count()).thenReturn(1L);

        PaginatedResponse<UsersDTO.UserListDTO> response = userService.getUserList(
                "Admin", "IT", "CHP", "username", "asc", 0, 10
        );

        assertEquals(1, response.getData().size());
        assertEquals("jdoe", response.getData().get(0).username());
    }

    @Test
    void updateUser_shouldUpdateUserSuccessfully() {
        Integer userId = 1;

        UserEntity user = new UserEntity();
        user.setId(userId);
        user.setUsername("olduser");
        user.setEmail("old@example.com");

        UserInfoEntity info = new UserInfoEntity();
        user.setUserInfo(info);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UsersDTO.UserDTO userDTO = new UsersDTO.UserDTO(
                userId,
                "newuser",
                "new@example.com",
                Set.of(),
                new UsersDTO.UserInfoDTO("First", "Last", "Addr", "0123456789",
                        LocalDate.of(1990, 1, 1), "123456", LocalDate.of(2010, 1, 1),
                        "City", LocalDate.of(2030, 1, 1), "INS123", "TAX123", true,
                        null, null),
                Set.of()
        );

        userService.updateUser(userId, userDTO);

        verify(userRepository, times(1)).save(any(UserEntity.class));
        assertEquals("newuser", user.getUsername());
        assertEquals("new@example.com", user.getEmail());
    }

    @Test
    void updateUser_shouldThrowException_whenUserNotFound() {
        when(userRepository.findById(anyInt())).thenReturn(Optional.empty());

        UsersDTO.UserDTO dummyDTO = new UsersDTO.UserDTO(1, "x", "x@x.com", Set.of(), null, Set.of());

        assertThrows(APIException.class, () -> userService.updateUser(1, dummyDTO));
    }

    @Test
    void updateUserContract_shouldCreateContractSuccessfully() {
        Integer userId = 1;
        UserEntity user = new UserEntity();
        user.setId(userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UsersDTO.EmployeeContractDTO dto = new UsersDTO.EmployeeContractDTO(
                "HD01", LocalDate.now(), LocalDate.now().plusDays(30), "Manager",
                BigDecimal.valueOf(5000), "http://file.pdf"
        );

        userService.updateUserContract(userId, dto);

        verify(employeeContractRepository, times(1)).save(any(EmployeeContractEntity.class));
    }

    @Test
    void updateUserContract_shouldThrowException_whenUserNotFound() {
        when(userRepository.findById(anyInt())).thenReturn(Optional.empty());

        UsersDTO.EmployeeContractDTO dto = new UsersDTO.EmployeeContractDTO(
                "HD01", LocalDate.now(), LocalDate.now().plusDays(30), "Manager",
                BigDecimal.valueOf(5000), "http://file.pdf"
        );

        assertThrows(APIException.class, () -> userService.updateUserContract(1, dto));
    }
}
