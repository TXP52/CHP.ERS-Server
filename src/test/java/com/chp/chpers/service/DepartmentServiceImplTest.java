//package com.chp.chpers.service;
//
//import com.chp.chpers.common.constant.ErrorEnum;
//import com.chp.chpers.common.event.cache.UserContextChangedEvent;
//import com.chp.chpers.common.exception.APIException;
//import com.chp.chpers.common.util.CommonUtil;
//import com.chp.chpers.dto.DepartmentDTO;
//import com.chp.chpers.entity.DepartmentEntity;
//import com.chp.chpers.entity.UserEntity;
//import com.chp.chpers.entity.UserInfoEntity;
//import com.chp.chpers.repository.DepartmentRepository;
//import com.chp.chpers.repository.UserRepository;
//import com.chp.chpers.service.impl.DepartmentServiceImpl;
//import com.chp.chpers.util.CommonUtils;
//import com.fasterxml.jackson.databind.node.ArrayNode;
//import com.fasterxml.jackson.databind.node.ObjectNode;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.*;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.context.ApplicationEventPublisher;
//
//import java.time.LocalDate;
//import java.util.ArrayList;
//import java.util.Collections;
//import java.util.List;
//import java.util.Optional;
//import java.util.stream.Collectors;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.ArgumentMatchers.anyInt;
//import static org.mockito.Mockito.*;
//
//@ExtendWith(MockitoExtension.class)
//@DisplayName("DepartmentServiceImpl Tests")
//class DepartmentServiceImplTest {
//
//    @Mock
//    private DepartmentRepository deptRepo;
//
//    @Mock
//    private UserRepository userRepo;
//
//    @InjectMocks
//    private DepartmentServiceImpl departmentService;
//
//    @Mock
//    private ApplicationEventPublisher eventPublisher;
//
//    private UserEntity departmentHead;
//    private DepartmentEntity department;
//    private DepartmentDTO.CreateDepartmentRequest createRequest;
//    private DepartmentDTO.UpdateDepartmentRequest updateRequest;
//    private DepartmentDTO.CreateDepartmentPayload createRequestPayload;
//
//    @BeforeEach
//    void setUp() {
//        departmentHead = new UserEntity();
//        departmentHead.setId(1);
//        departmentHead.setUsername("head_user");
//        UserInfoEntity headInfo = new UserInfoEntity();
//        headInfo.setFirstName("John");
//        headInfo.setLastName("Doe");
//        departmentHead.setUserInfo(headInfo);
//
//        department = new DepartmentEntity();
//        department.setId(101);
//        department.setName("Phòng Kỹ thuật");
//        department.setDepartmentCode("TECH");
//        department.setDepartmentHead(departmentHead);
//        department.setEstablishedDate(LocalDate.now().minusYears(1));
//        department.setIsDeleted(false);
//        department.setHistory(CommonUtils.MAPPER.createArrayNode());
//
//        createRequest = new DepartmentDTO.CreateDepartmentRequest(
//                departmentHead.getId(),
//                "SALES",
//                "Phòng Kinh doanh",
//                "Phụ trách bán hàng",
//                LocalDate.now()
//        );
//
//        createRequestPayload = new DepartmentDTO.CreateDepartmentPayload(
//                createRequest.departmentHeadId(),
//                createRequest.departmentCode(),
//                createRequest.name(),
//                createRequest.description(),
//                createRequest.establishedDate(),
//                CommonUtil.generateFullName(departmentHead.getUserInfo())
//        );
//
//        updateRequest = new DepartmentDTO.UpdateDepartmentRequest(
//                departmentHead.getId(),
//                "TECH_UPDATED",
//                "Phòng Kỹ thuật Mới",
//                "Mô tả cập nhật",
//                LocalDate.now()
//        );
//    }
//
//    @Test
//    @DisplayName("createDepartment - Thành công")
//    void createDepartment_Success() {
//        try (MockedStatic<CommonUtils> mockedUtils = Mockito.mockStatic(CommonUtils.class)) {
//            mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
//            // Cho phép các phương thức khác của CommonUtils chạy code thật
//            mockedUtils.when(() -> CommonUtils.appendHistory(any(), any())).thenCallRealMethod();
//            mockedUtils.when(() -> CommonUtils.toDepartmentSnapshot(any())).thenCallRealMethod();
//
//            when(userRepo.findById(anyInt())).thenReturn(Optional.of(departmentHead));
//            when(deptRepo.save(any(DepartmentEntity.class))).thenAnswer(invocation -> {
//                DepartmentEntity savedDept = invocation.getArgument(0);
//                savedDept.setId(102);
//                return savedDept;
//            });
//
//            Integer newDeptId = departmentService.createDepartment(createRequestPayload);
//
//            assertNotNull(newDeptId);
//            assertEquals(102, newDeptId);
//
//            ArgumentCaptor<DepartmentEntity> captor = ArgumentCaptor.forClass(DepartmentEntity.class);
//            verify(deptRepo, times(1)).save(captor.capture());
//            DepartmentEntity capturedDept = captor.getValue();
//
//            assertEquals("SALES", capturedDept.getDepartmentCode());
//            assertFalse(capturedDept.getIsDeleted());
//            assertEquals("admin", capturedDept.getCreatedBy());
//        }
//    }
//
//    @Test
//    @DisplayName("createDepartment - Lỗi: Không tìm thấy trưởng phòng (DepartmentHead)")
//    void createDepartment_ShouldThrowException_WhenHeadNotFound() {
//        when(userRepo.findById(anyInt())).thenReturn(Optional.empty());
//
//        APIException exception = assertThrows(APIException.class,
//                () -> departmentService.createDepartment(createRequestPayload));
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), exception.getErrorCode());
//        assertEquals("Tài nguyên không tồn tại", exception.getMessage());
//        verify(deptRepo, never()).save(any());
//    }
//
//    @Test
//    @DisplayName("updateDepartment - Thành công")
//    void updateDepartment_Success() {
//        try (MockedStatic<CommonUtils> mockedUtils = Mockito.mockStatic(CommonUtils.class)) {
//            // **SỬA LỖI QUAN TRỌNG NHẤT**
//            // Chỉ định rõ phương thức nào cần mock, phương thức nào cần gọi code thật.
//            mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("updater_admin");
//            mockedUtils.when(() -> CommonUtils.toDepartmentSnapshot(any(DepartmentEntity.class))).thenCallRealMethod();
//            mockedUtils.when(() -> CommonUtils.appendHistory(any(), any(ObjectNode.class))).thenCallRealMethod();
//
//            when(deptRepo.findByIdAndIsDeletedFalse(department.getId())).thenReturn(department);
//            when(userRepo.findById(updateRequest.departmentHeadId())).thenReturn(Optional.of(departmentHead));
//            when(deptRepo.save(any(DepartmentEntity.class))).thenReturn(department);
//
//            departmentService.updateDepartment(department.getId(), updateRequest);
//
//            ArgumentCaptor<DepartmentEntity> captor = ArgumentCaptor.forClass(DepartmentEntity.class);
//            verify(deptRepo, times(1)).save(captor.capture());
//            DepartmentEntity updatedDept = captor.getValue();
//
//            assertEquals("TECH_UPDATED", updatedDept.getDepartmentCode());
//            assertEquals("Phòng Kỹ thuật Mới", updatedDept.getName());
//            assertEquals("updater_admin", updatedDept.getUpdatedBy());
//
//            // Assertion này bây giờ sẽ pass
//            assertNotNull(updatedDept.getHistory());
//            assertEquals(1, updatedDept.getHistory().size());
//        }
//    }
//
//    @Test
//    @DisplayName("updateDepartment - Lỗi: Phòng ban không tồn tại")
//    void updateDepartment_ShouldThrowException_WhenDepartmentNotFound() {
//        when(deptRepo.findByIdAndIsDeletedFalse(anyInt())).thenReturn(null);
//
//        APIException exception = assertThrows(APIException.class,
//                () -> departmentService.updateDepartment(999, updateRequest));
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), exception.getErrorCode());
//        assertEquals("Tài nguyên không tồn tại", exception.getMessage());
//        verify(deptRepo, never()).save(any());
//    }
//
//    @Test
//    @DisplayName("updateDepartment - Lỗi: Trưởng phòng mới không tồn tại")
//    void updateDepartment_ShouldThrowException_WhenNewHeadNotFound() {
//        when(deptRepo.findByIdAndIsDeletedFalse(department.getId())).thenReturn(department);
//        when(userRepo.findById(updateRequest.departmentHeadId())).thenReturn(Optional.empty());
//
//        APIException exception = assertThrows(APIException.class,
//                () -> departmentService.updateDepartment(department.getId(), updateRequest));
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), exception.getErrorCode());
//        assertEquals("Tài nguyên không tồn tại", exception.getMessage());
//        verify(deptRepo, never()).save(any());
//    }
//
//    @Test
//    @DisplayName("disableDepartment - Thành công")
//    void disableDepartment_Success() {
//        when(deptRepo.findByIdAndIsDeletedFalse(department.getId())).thenReturn(department);
//
//        departmentService.disableDepartment(department.getId());
//
//        ArgumentCaptor<DepartmentEntity> captor = ArgumentCaptor.forClass(DepartmentEntity.class);
//        verify(deptRepo, times(1)).save(captor.capture());
//
//        assertTrue(captor.getValue().getIsDeleted());
//        assertNotNull(captor.getValue().getUpdatedAt());
//    }
//
//    @Test
//    @DisplayName("disableDepartment - Lỗi: Phòng ban không tồn tại")
//    void disableDepartment_ShouldThrowException_WhenDepartmentNotFound() {
//        when(deptRepo.findByIdAndIsDeletedFalse(anyInt())).thenReturn(null);
//
//        APIException exception = assertThrows(APIException.class,
//                () -> departmentService.disableDepartment(999));
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), exception.getErrorCode());
//        verify(deptRepo, never()).save(any());
//    }
//
//    @Test
//    @DisplayName("getDepartmentDetail - Thành công (có trưởng phòng)")
//    void getDepartmentDetail_Success_WithHead() {
//        when(deptRepo.findByIdAndIsDeletedFalse(department.getId())).thenReturn(department);
//
//        DepartmentDTO.DepartmentDetail detail = departmentService.getDepartmentDetail(department.getId());
//
//        assertNotNull(detail);
//        assertEquals(department.getId(), detail.id());
//        assertEquals(department.getName(), detail.name());
//        assertNotNull(detail.departmentHead());
//        assertEquals(departmentHead.getId(), detail.departmentHead().userId());
//        assertEquals("John Doe", detail.departmentHead().fullName());
//    }
//
//    @Test
//    @DisplayName("getDepartmentDetail - Thành công (không có trưởng phòng)")
//    void getDepartmentDetail_Success_WithoutHead() {
//        department.setDepartmentHead(null);
//        when(deptRepo.findByIdAndIsDeletedFalse(department.getId())).thenReturn(department);
//
//        DepartmentDTO.DepartmentDetail detail = departmentService.getDepartmentDetail(department.getId());
//
//        assertNotNull(detail);
//        assertEquals(department.getName(), detail.name());
//        assertNull(detail.departmentHead());
//    }
//
//    @Test
//    @DisplayName("getDepartmentDetail - Lỗi: Phòng ban không tồn tại")
//    void getDepartmentDetail_ShouldThrowException_WhenNotFound() {
//        when(deptRepo.findByIdAndIsDeletedFalse(999)).thenReturn(null);
//        assertThrows(APIException.class, () -> departmentService.getDepartmentDetail(999));
//    }
//
//
//    @Test
//    @DisplayName("listDepartments - Thành công (trả về danh sách)")
//    void listDepartments_Success() {
//        DepartmentEntity dept2 = new DepartmentEntity();
//        dept2.setId(102);
//        dept2.setName("Phòng Marketing");
//        dept2.setDepartmentCode("MKT");
//        dept2.setDepartmentHead(null);
//
//        when(deptRepo.findByIsDeletedFalse()).thenReturn(new ArrayList<>(List.of(department, dept2)));
//
//        DepartmentDTO.DepartmentListResponse response = departmentService.listDepartments();
//
//        assertNotNull(response);
//        assertEquals(2, response.departments().size());
//        assertEquals("MKT", response.departments().get(0).departmentCode());
//        assertEquals("TECH", response.departments().get(1).departmentCode());
//    }
//
//    @Test
//    @DisplayName("listDepartments - Thành công (trả về danh sách rỗng)")
//    void listDepartments_Success_EmptyList() {
//        when(deptRepo.findByIsDeletedFalse()).thenReturn(Collections.emptyList());
//
//        DepartmentDTO.DepartmentListResponse response = departmentService.listDepartments();
//
//        assertNotNull(response);
//        assertTrue(response.departments().isEmpty());
//    }
//
//    @Test
//    @DisplayName("assignUsersToDepartment - Thành công")
//    void assignUsersToDepartment_Success() {
//        UserEntity userToAssign1 = new UserEntity();
//        userToAssign1.setId(201);
//        UserEntity userToAssign2 = new UserEntity();
//        userToAssign2.setId(202);
//        List<Integer> userIds = List.of(201, 202);
//
//        when(deptRepo.findByIdAndIsDeletedFalse(department.getId())).thenReturn(department);
//        when(userRepo.findAllById(userIds)).thenReturn(List.of(userToAssign1, userToAssign2));
//
//        departmentService.assignUsersToDepartment(department.getId(), userIds);
//
//        verify(userRepo, times(1)).saveAll(anyList());
//        verify(eventPublisher, times(userIds.size())).publishEvent(any(UserContextChangedEvent.class));
//        assertEquals(department, userToAssign1.getDepartment());
//        assertEquals(department, userToAssign2.getDepartment());
//    }
//
//    @Test
//    @DisplayName("assignUsersToDepartment - Lỗi: Phòng ban không tồn tại")
//    void assignUsersToDepartment_ShouldThrowException_WhenDepartmentNotFound() {
//        when(deptRepo.findByIdAndIsDeletedFalse(999)).thenReturn(null);
//        List<Integer> userIds = List.of(201);
//
//        APIException exception = assertThrows(APIException.class,
//                () -> departmentService.assignUsersToDepartment(999, userIds));
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), exception.getErrorCode());
//        verify(userRepo, never()).findAllById(any());
//        verify(userRepo, never()).saveAll(any());
//    }
//
//    @Test
//    @DisplayName("assignUsersToDepartment - Lỗi: Một vài User không tồn tại")
//    void assignUsersToDepartment_ShouldThrowException_WhenSomeUsersNotFound() {
//        UserEntity existingUser = new UserEntity();
//        existingUser.setId(201);
//        List<Integer> userIds = List.of(201, 999);
//
//        when(deptRepo.findByIdAndIsDeletedFalse(department.getId())).thenReturn(department);
//        when(userRepo.findAllById(userIds)).thenReturn(List.of(existingUser));
//
//        APIException exception = assertThrows(APIException.class,
//                () -> departmentService.assignUsersToDepartment(department.getId(), userIds));
//
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), exception.getErrorCode());
//        assertEquals("Tài nguyên không tồn tại", exception.getMessage());
//        verify(userRepo, never()).saveAll(any());
//    }
//
//    @Test
//    @DisplayName("assignUsersToDepartment - Lỗi: Danh sách user ID rỗng")
//    void assignUsersToDepartment_ShouldThrowException_WhenUserListIsEmpty() {
//        List<Integer> emptyUserIds = Collections.emptyList();
//
//        APIException exception = assertThrows(APIException.class,
//                () -> departmentService.assignUsersToDepartment(department.getId(), emptyUserIds));
//
//        assertEquals(ErrorEnum.INVALID_INPUT_COMMON.getCode(), exception.getErrorCode());
//        assertEquals("Danh sách UserID không được rỗng.", exception.getMessage());
//    }
//}