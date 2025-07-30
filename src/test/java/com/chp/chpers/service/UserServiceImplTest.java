//package com.chp.chpers.service;
//
//import com.chp.chpers.common.constant.ErrorEnum;
//import com.chp.chpers.common.exception.APIException;
//import com.chp.chpers.common.util.CommonUtil;
//import com.chp.chpers.dto.FilterOptionsDTO;
//import com.chp.chpers.dto.UserSearchRequestDTO;
//import com.chp.chpers.dto.UsersDTO;
//import com.chp.chpers.entity.*;
//import com.chp.chpers.model.PaginatedResponse;
//import com.chp.chpers.repository.*;
//import com.chp.chpers.service.impl.UserServiceImpl;
//import com.chp.chpers.util.CommonUtils;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.Nested;
//import jakarta.persistence.criteria.*;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.*;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.context.ApplicationEventPublisher;
//import org.springframework.data.domain.*;
//import org.springframework.data.jpa.domain.Specification;
//
//import java.time.LocalDate;
//import java.time.LocalDateTime;
//import java.util.*;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.*;
//
//@ExtendWith(MockitoExtension.class)
//@DisplayName("Kiểm tra UserServiceImpl")
//class UserServiceImplTest {
//
//    @Mock
//    private UserRepository userRepository;
//    @Mock
//    private EmployeeContractRepository employeeContractRepository;
//    @Mock
//    private CertificateRepository certificateRepository;
//    @Mock
//    private ProjectParticipationRepository projectParticipationRepository;
//    @Mock
//    private ProjectCategoryRepository projectCategoryRepository;
//    @Mock
//    private CompanyCategoryRepository companyCategoryRepository;
//    @Mock
//    private SkillRepository skillRepository;
//    @Mock
//    private CertificateTagRepository tagRepository;
//    @Mock
//    private ProjectPermissionRepository projectPermissionRepository;
//    @Mock
//    private ApplicationEventPublisher eventPublisher;
//
//    @InjectMocks
//    private UserServiceImpl userService;
//
//    private UserEntity user;
//    private UserInfoEntity userInfo;
//    private RoleEntity role;
//    private DepartmentEntity department;
//    private CompanyEntity company;
//
//    @BeforeEach
//    void setUp() {
//        department = new DepartmentEntity();
//        department.setId(10);
//        department.setName("Tech Department");
//
//        company = new CompanyEntity();
//        company.setId(20);
//        company.setName("Test Company");
//
//        role = new RoleEntity();
//        role.setId(30);
//        role.setName("DEVELOPER");
//
//        userInfo = new UserInfoEntity();
//        userInfo.setFirstName("John");
//        userInfo.setLastName("Doe");
//        userInfo.setAddress("123 Test St");
//        userInfo.setPhone("0987654321");
//        userInfo.setDateOfBirth(LocalDate.of(1990, 1, 1));
//        userInfo.setGender(true);
//        userInfo.setIdentification("123456789");
//        userInfo.setHistory(CommonUtils.MAPPER.createArrayNode());
//
//        user = new UserEntity();
//        user.setId(1);
//        user.setUsername("johndoe");
//        user.setEmail("johndoe@example.com");
//        user.setAvatarUrl("avatar.url");
//        user.setUserInfo(userInfo);
//        user.setDepartment(department);
//        user.setDirectedCompanies(new HashSet<>(Collections.singletonList(company)));
//        user.setRoles(new HashSet<>(Collections.singletonList(role)));
//        user.setIsDeleted(false);
//
//        userInfo.setUser(user);
//    }
//
//
//    // =======================================   getUserDetail  =======================================
//    @Test
//    @DisplayName("getUserDetail - Should return user details when user is found")
//    void getUserDetail_whenUserExists_shouldReturnUserDTO() {
//        when(userRepository.findById(1)).thenReturn(Optional.of(user));
//
//        UsersDTO.UserDTO result = userService.getUserDetail(1);
//
//        assertNotNull(result);
//        assertEquals(user.getId(), result.userId());
//        assertEquals(user.getUsername(), result.username());
//        assertEquals("John", result.userInfo().firstName());
//        assertEquals(1, result.roles().size());
//        assertEquals("DEVELOPER", result.roles().iterator().next().roleName());
//        verify(userRepository).findById(1);
//    }
//
//    @Test
//    @DisplayName("getUserDetail - Should throw exception when user not found")
//    void getUserDetail_whenUserNotFound_shouldThrowAPIException() {
//        when(userRepository.findById(99)).thenReturn(Optional.empty());
//
//        APIException exception = assertThrows(APIException.class, () -> userService.getUserDetail(99));
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), exception.getErrorCode());
//    }
//
//    @Test
//    @DisplayName("getUserDetail - Should handle null UserInfo gracefully")
//    void getUserDetail_whenUserInfoIsNull_shouldReturnDtoWithNullInfo() {
//        user.setUserInfo(null);
//        when(userRepository.findById(1)).thenReturn(Optional.of(user));
//
//        UsersDTO.UserDTO result = userService.getUserDetail(1);
//
//        assertNotNull(result);
//        assertNotNull(result.userInfo()); // The DTO itself should not be null
//        assertNull(result.userInfo().firstName()); // But its fields should be
//    }
//
//    // =======================================   updateUser  =======================================
//    @Test
//    @DisplayName("updateUser - Should update user info successfully")
//    void updateUser_whenUserExists_shouldUpdateAndSave() {
//        try (MockedStatic<CommonUtils> mockedUtils = mockStatic(CommonUtils.class)) {
//            UsersDTO.UserInfoDTO updateRequest = new UsersDTO.UserInfoDTO(
//                    "Jane", "Doe", "456 New St", "0123456789",
//                    LocalDate.of(1991, 2, 2), "987654321",
//                    LocalDate.of(2020, 1, 1), "New Place",
//                    LocalDate.of(2030, 1, 1), "INS123", "TAX456", false, null, null
//            );
//
//            mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
//            mockedUtils.when(() -> CommonUtils.toUserInfoSnapshot(any(UserInfoEntity.class))).thenCallRealMethod();
//            mockedUtils.when(() -> CommonUtils.appendHistory(any(), any())).thenCallRealMethod();
//
//            when(userRepository.findById(1)).thenReturn(Optional.of(user));
//            when(userRepository.save(any(UserEntity.class))).thenReturn(user);
//
//            assertDoesNotThrow(() -> userService.updateUser(1, updateRequest));
//
//            ArgumentCaptor<UserEntity> userCaptor = ArgumentCaptor.forClass(UserEntity.class);
//            verify(userRepository).save(userCaptor.capture());
//
//            verify(eventPublisher, times(1)).publishEvent(any());
//
//            UserInfoEntity updatedInfo = userCaptor.getValue().getUserInfo();
//            assertEquals("Jane", updatedInfo.getFirstName());
//            assertEquals("456 New St", updatedInfo.getAddress());
//            assertFalse(updatedInfo.getHistory().isEmpty());
//        }
//    }
//
//    @Test
//    @DisplayName("updateUser - Should throw exception when user not found")
//    void updateUser_whenUserNotFound_shouldThrowAPIException() {
//        when(userRepository.findById(99)).thenReturn(Optional.empty());
//        UsersDTO.UserInfoDTO dto = new UsersDTO.UserInfoDTO(null, null, null, null, null, null, null, null, null, null, null, null, null, null);
//
//        assertThrows(APIException.class, () -> userService.updateUser(99, dto));
//    }
//
//    @Test
//    @DisplayName("updateUser - Should throw exception when UserInfo is null")
//    void updateUser_whenUserInfoIsNull_shouldThrowAPIException() {
//        user.setUserInfo(null);
//        when(userRepository.findById(1)).thenReturn(Optional.of(user));
//        UsersDTO.UserInfoDTO dto = new UsersDTO.UserInfoDTO(null, null, null, null, null, null, null, null, null, null, null, null, null, null);
//
//        APIException exception = assertThrows(APIException.class, () -> userService.updateUser(1, dto));
//        assertEquals(ErrorEnum.INVALID_REQUEST.getCode(), exception.getErrorCode());
//    }
//
//    @Test
//    @DisplayName("updateUserContract - Should create and save contract")
//    void updateUserContract_whenUserExists_shouldCreateContract() {
//        UsersDTO.EmployeeContractDTO contractDTO = new UsersDTO.EmployeeContractDTO(
//                "C-123", (byte)1, LocalDate.now(), LocalDate.now().plusYears(1), LocalDate.now(), "http://file.url"
//        );
//
//        when(userRepository.findById(1)).thenReturn(Optional.of(user));
//
//        userService.updateUserContract(1, contractDTO);
//
//        ArgumentCaptor<EmployeeContractEntity> captor = ArgumentCaptor.forClass(EmployeeContractEntity.class);
//        verify(employeeContractRepository).save(captor.capture());
//
//        assertEquals("C-123", captor.getValue().getContractNo());
//        assertEquals(user, captor.getValue().getUser());
//    }
//
//    @Test
//    @DisplayName("updateUserContract - Should throw exception when user not found")
//    void updateUserContract_whenUserNotFound_shouldThrowAPIException() {
//        when(userRepository.findById(99)).thenReturn(Optional.empty());
//        UsersDTO.EmployeeContractDTO dto = new UsersDTO.EmployeeContractDTO(null, null, null, null, null, null);
//
//        assertThrows(APIException.class, () -> userService.updateUserContract(99, dto));
//    }
//
//    // =======================================   getUserList  =======================================
//    @Test
//    @DisplayName("getUserList - Should return paginated list of users")
//    void getUserList_shouldReturnPaginatedResponse() {
//        Page<UserEntity> userPage = new PageImpl<>(Collections.singletonList(user));
//        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(userPage);
//
//        PaginatedResponse<UsersDTO.UserListDTO> response = userService.getUserList(null, null, null, "username", "asc", 0, 10);
//
//        assertNotNull(response);
//        assertEquals(1, response.getData().size());
//        assertEquals("johndoe", response.getData().get(0).username());
//        assertEquals("John Doe", response.getData().get(0).fullName());
//        assertEquals("Tech Department", response.getData().get(0).departmentName());
//        assertEquals("Test Company", response.getData().get(0).companyName());
//        assertEquals("DEVELOPER", response.getData().get(0).roleName());
//    }
//
//    // =======================================   getFilterOptions  =======================================
//    @Test
//    @DisplayName("getFilterOptions - Should aggregate options from all repositories")
//    void getFilterOptions_shouldReturnAllOptions() {
//        when(certificateRepository.findDistinctMajors()).thenReturn(List.of("IT"));
//        when(certificateRepository.findDistinctRanks()).thenReturn(List.of("Excellent"));
//        when(projectParticipationRepository.findDistinctProjectRoles()).thenReturn(List.of("Developer"));
//        when(projectCategoryRepository.findDistinctProjectTypes()).thenReturn(List.of("Civil"));
//        when(projectCategoryRepository.findDistinctConstructionLevels()).thenReturn(List.of(1));
//        when(companyCategoryRepository.findByIsDeletedFalse()).thenReturn(List.of(CompanyCategoryEntity.builder().id(1).companyName("Partner A").build()));
//        when(skillRepository.findAll(any(Sort.class))).thenReturn(List.of(SkillEntity.builder().id(1).name("Java").build()));
//        when(tagRepository.findAll(any(Sort.class))).thenReturn(List.of(CertificateTagEntity.builder().id(1).name("Official").build()));
//
//        FilterOptionsDTO.FilterOptionsResponse result = userService.getFilterOptions();
//
//        assertEquals(1, result.allMajors().size());
//        assertEquals(1, result.allRanks().size());
//        assertEquals(1, result.allProjectRoles().size());
//        assertEquals(1, result.allProjectTypes().size());
//        assertEquals(1, result.allConstructionLevels().size());
//        assertEquals(1, result.allCompanies().size());
//        assertEquals(1, result.allSkills().size());
//        assertEquals(1, result.allTags().size());
//        assertEquals("Java", result.allSkills().get(0).name());
//    }
//
//    // =======================================   searchUsers  =======================================
//    @Test
//    @DisplayName("searchUsers - Should build specification and return paginated users")
//    void searchUsers_withCriteria_shouldReturnPaginatedResponse() {
//        UserSearchRequestDTO.UserSearchRequest request = new UserSearchRequestDTO.UserSearchRequest(
//                null, null, null, null, null, null, true,
//                null, 5, 10, null, List.of(1), 1, 0, 10, "username", "asc"
//        );
//
//        Page<UserEntity> userPage = new PageImpl<>(Collections.singletonList(user));
//        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(userPage);
//        when(projectPermissionRepository.findByUsers_IdAndIsDeletedFalse(anyInt())).thenReturn(new ArrayList<>());
//
//        PaginatedResponse<UsersDTO.UserListDTO> response = userService.searchUsers(request);
//
//        assertNotNull(response);
//        assertEquals(1, response.getData().size());
//        assertEquals("johndoe", response.getData().get(0).username());
//
//        // Verify defaults from record DTO are used if null
//        assertEquals(0, request.page());
//        assertEquals(10, request.size());
//        assertEquals("username", request.sortBy());
//        assertEquals("asc", request.sortDir());
//    }
//
//    @Test
//    @DisplayName("searchUsers - Should correctly set 'isJoined' flag")
//    void searchUsers_shouldCorrectlySetJoinedFlag() {
//        // User with ID 1 is a member, User with ID 2 is not
//        UserEntity user2 = new UserEntity();
//        user2.setId(2);
//        user2.setUserInfo(new UserInfoEntity());
//        user2.setRoles(new HashSet<>());
//        user2.setDirectedCompanies(new HashSet<>());
//
//        Page<UserEntity> userPage = new PageImpl<>(List.of(user, user2));
//        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(userPage);
//
//        // Mock project permission repo to return only user with ID 1
//        ProjectPermissionEntity permission = new ProjectPermissionEntity();
//        permission.setUsers(user);
//        when(projectPermissionRepository.findByUsers_IdAndIsDeletedFalse(anyInt()))
//                .thenReturn(List.of(permission));
//
//        UserSearchRequestDTO.UserSearchRequest request = new UserSearchRequestDTO.UserSearchRequest(
//                null, null, null, null, null, null, null,
//                null, null, null, null, null, 1, 0, 10, "id", "asc"
//        );
//
//        PaginatedResponse<UsersDTO.UserListDTO> response = userService.searchUsers(request);
//
//        assertNotNull(response);
//        assertEquals(2, response.getData().size());
//
//        UsersDTO.UserListDTO user1Dto = response.getData().stream().filter(u -> u.userId().equals(1)).findFirst().orElseThrow();
//        UsersDTO.UserListDTO user2Dto = response.getData().stream().filter(u -> u.userId().equals(2)).findFirst().orElseThrow();
//
//        assertTrue(user1Dto.joined());
//        assertFalse(user2Dto.joined());
//    }
//
//    @Test
//    @DisplayName("searchUsers - Should handle all search criteria types")
//    void searchUsers_handlesAllCriteria() {
//        // This test verifies that the specification can be built with all possible criteria
//        // without throwing an error. It doesn't check the correctness of the SQL, which is an integration test concern.
//        UserSearchRequestDTO.UserSearchRequest request = new UserSearchRequestDTO.UserSearchRequest(
//                "CS", "CS", "Good", "Dev", "TypeA", 1, true,
//                List.of(10), 1, 5, List.of(20), List.of(30), 1,
//                0, 10, "username", "asc"
//        );
//
//        when(userRepository.findAll(any(Specification.class), any(Pageable.class)))
//                .thenReturn(new PageImpl<>(Collections.emptyList()));
//        when(projectPermissionRepository.findByUsers_IdAndIsDeletedFalse(anyInt())).thenReturn(new ArrayList<>());
//
//        assertDoesNotThrow(() -> userService.searchUsers(request));
//
//        verify(userRepository).findAll(any(Specification.class), any(Pageable.class));
//    }
//
//    @Test
//    @DisplayName("searchUsersUnified - Should map entities correctly to DTOs")
//    void searchUsersUnified_shouldReturnPaginatedAndMappedUsers() {
//        // Arrange
//        // Tạo thêm một user với dữ liệu null/rỗng để kiểm tra logic mapping
//        UserEntity userWithNulls = new UserEntity();
//        userWithNulls.setId(2);
//        userWithNulls.setUsername("testuser");
//        userWithNulls.setEmail("test@example.com");
//        userWithNulls.setUserInfo(null); // UserInfo là null
//        userWithNulls.setDepartment(null); // Phòng ban là null
//        userWithNulls.setRoles(new HashSet<>()); // Không có vai trò
//        userWithNulls.setDirectedCompanies(new HashSet<>()); // Không thuộc công ty nào
//
//        List<UserEntity> userList = Arrays.asList(user, userWithNulls);
//        Page<UserEntity> userPage = new PageImpl<>(userList, PageRequest.of(0, 10), userList.size());
//
//        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(userPage);
//
//        // Mock phương thức static `generateFullName`
//        try (MockedStatic<CommonUtil> mockedCommonUtil = mockStatic(CommonUtil.class)) {
//            mockedCommonUtil.when(() -> CommonUtil.generateFullName(user.getUserInfo())).thenReturn("John Doe");
//            mockedCommonUtil.when(() -> CommonUtil.generateFullName(null)).thenReturn(""); // For userWithNulls
//
//            // Act
//            PaginatedResponse<UsersDTO.UserListDTO> response = userService.searchUsersUnified("test", "all", 0, 10, "username", "asc");
//
//            // Assert
//            assertNotNull(response);
//            assertEquals(2, response.getData().size());
//            assertEquals(0, response.getCurrentPage());
//            assertEquals(1, response.getTotalPages());
//            assertEquals(2, response.getTotalItems());
//
//            // Kiểm tra User 1 (có đầy đủ dữ liệu)
//            UsersDTO.UserListDTO dto1 = response.getData().get(0);
//            assertEquals(user.getId(), dto1.userId());
//            assertEquals("John Doe", dto1.fullName());
//            assertEquals(department.getName(), dto1.departmentName());
//            assertEquals(company.getName(), dto1.companyName());
//            assertEquals(role.getName(), dto1.roleName());
//            assertEquals(user.getAvatarUrl(), dto1.avatarUrl());
//            assertNull(dto1.joined()); // `joined` không được set trong phương thức này
//
//            // Kiểm tra User 2 (dữ liệu null/rỗng)
//            UsersDTO.UserListDTO dto2 = response.getData().get(1);
//            assertEquals(userWithNulls.getId(), dto2.userId());
//            assertEquals("", dto2.fullName()); // Phải trả về chuỗi rỗng
//            assertEquals("", dto2.departmentName()); // Phải trả về chuỗi rỗng
//            assertEquals("", dto2.companyName()); // Phải trả về chuỗi rỗng
//            assertEquals("", dto2.roleName()); // Phải trả về chuỗi rỗng
//        }
//    }
//
//    @Test
//    @DisplayName("searchUsersUnified - Should trigger different specifications for each 'searchBy' case")
//    void searchUsersUnified_forEachSearchBy() {
//        // Arrange
//        // Mục tiêu của test này là đảm bảo các nhánh trong switch-case được thực thi.
//        // Chúng ta không cần kết quả trả về phức tạp.
//        Page<UserEntity> emptyPage = new PageImpl<>(Collections.emptyList());
//        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(emptyPage);
//
//        // Act & Assert
//        // Gọi phương thức với từng giá trị của `searchBy`
//        assertDoesNotThrow(() -> userService.searchUsersUnified("test", "username", 0, 10, "id", "asc"));
//        assertDoesNotThrow(() -> userService.searchUsersUnified("test", "email", 0, 10, "id", "asc"));
//        assertDoesNotThrow(() -> userService.searchUsersUnified("test", "fullname", 0, 10, "id", "asc"));
//        assertDoesNotThrow(() -> userService.searchUsersUnified("test", "role", 0, 10, "id", "asc"));
//        assertDoesNotThrow(() -> userService.searchUsersUnified("test", "department", 0, 10, "id", "asc"));
//        assertDoesNotThrow(() -> userService.searchUsersUnified("test", "company", 0, 10, "id", "asc"));
//        assertDoesNotThrow(() -> userService.searchUsersUnified("test", "all", 0, 10, "id", "asc"));
//        assertDoesNotThrow(() -> userService.searchUsersUnified("test", "defaultcase", 0, 10, "id", "asc")); // Kiểm tra default case
//
//        // Xác minh rằng phương thức `findAll` đã được gọi 8 lần
//        verify(userRepository, times(8)).findAll(any(Specification.class), any(Pageable.class));
//    }
//
//    @Test
//    @DisplayName("searchUsersUnified - Should handle no search term")
//    void searchUsersUnified_whenNoSearchTerm_shouldStillWork() {
//        // Arrange
//        Page<UserEntity> userPage = new PageImpl<>(Collections.singletonList(user));
//        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(userPage);
//
//        // Act & Assert
//        // Gọi phương thức với searchTerm là null hoặc rỗng
//        try (MockedStatic<CommonUtil> mockedCommonUtil = mockStatic(CommonUtil.class)) {
//            mockedCommonUtil.when(() -> CommonUtil.generateFullName(any())).thenReturn("John Doe");
//            assertDoesNotThrow(() -> userService.searchUsersUnified(null, "all", 0, 10, "id", "asc"));
//            assertDoesNotThrow(() -> userService.searchUsersUnified("  ", "all", 0, 10, "id", "asc"));
//        }
//
//        // Xác minh `findAll` vẫn được gọi
//        verify(userRepository, times(2)).findAll(any(Specification.class), any(Pageable.class));
//    }
//}