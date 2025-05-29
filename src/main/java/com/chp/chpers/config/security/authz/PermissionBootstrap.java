//package com.chp.chpers.config.security.authz;
//
//import com.chp.chpers.common.constant.OpEnum;
//import com.chp.chpers.common.constant.ResourceEnum;
//import com.chp.chpers.entity.PermissionEntity;
//import com.chp.chpers.entity.ResourceEntity;
//import com.chp.chpers.repository.PermissionEntityRepository;
//import com.chp.chpers.repository.ResourceEntityRepository;
//import jakarta.transaction.Transactional;
//import lombok.RequiredArgsConstructor;
//import org.springframework.boot.ApplicationArguments;
//import org.springframework.boot.ApplicationRunner;
//import org.springframework.stereotype.Component;
//
//@Component
//@RequiredArgsConstructor
//public class PermissionBootstrap implements ApplicationRunner {
//
//    private final PermissionEntityRepository permRepo;
//    private final ResourceEntityRepository resourceRepo;
//
//    @Transactional
//    @Override
//    public void run(ApplicationArguments args) {
//        for (ResourceEnum res : ResourceEnum.values()) {
//            // 1) bảo đảm resource tồn tại
//            ResourceEntity r = resourceRepo.findByCode(res.name())
//                    .orElseGet(() -> resourceRepo.save(
//                            ResourceEntity.builder()
//                                    .code(res.name())
//                                    .build()));
//
//
//            // 2) bảo đảm mọi operation tồn tại
//            for (OpEnum op : OpEnum.values()) {
//                String name = res.name() + ":" + op.name();
//                if (!permRepo.existsByName(name)) {
//                    PermissionEntity p = new PermissionEntity();
//                    p.setResource(r);
//                    p.setOperation(op);
//                    p.setName(name);
//                    permRepo.save(p);
//                }
//            }
//            // 3) bảo đảm ADMIN có quyền đầy đủ
//            String adminPermName = "ROLE_ADMIN";
//            if (!permRepo.existsByName(adminPermName)) {
//                PermissionEntity adminPerm = new PermissionEntity();
//                adminPerm.setResource(r);
//                adminPerm.setOperation(OpEnum.ALL);
//                adminPerm.setName(adminPermName);
//                permRepo.save(adminPerm);
//            }
//
//        }
//    }
//
//}
