package com.chp.chpers.common.listener;

import com.chp.chpers.common.event.category.CompanyCreatedEvent;
import com.chp.chpers.common.event.category.CompanyUpdatedEvent;
import com.chp.chpers.common.event.category.ProjectCreatedEvent;
import com.chp.chpers.common.event.category.ProjectUpdatedEvent;
import com.chp.chpers.repository.CompanyCategoryRepository;
import com.chp.chpers.repository.ProjectCategoryRepository;
import com.chp.chpers.entity.CompanyCategoryEntity;
import com.chp.chpers.entity.ProjectCategoryEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class CategorySyncListener {

    private final ProjectCategoryRepository projectCategoryRepo;
    private final CompanyCategoryRepository companyCategoryRepo;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleProjectCreated(ProjectCreatedEvent event) {
        log.info("Received ProjectCreatedEvent, checking for project category sync for: {}", event.getProjectName());

        projectCategoryRepo.findByProjectNameIgnoreCaseAndIsDeletedFalse(event.getProjectName())
                .ifPresentOrElse(
                        (existingCategory) -> log.info("Project category '{}' already exists. No action needed.", event.getProjectName()),
                        () -> {
                            ProjectCategoryEntity newCategory = ProjectCategoryEntity.builder()
                                    .projectName(event.getProjectName())
                                    .projectType(event.getProjectType())
                                    .description("Tự động tạo từ dự án mới.")
                                    .isDeleted(false)
                                    .createdAt(LocalDateTime.now())
                                    .createdBy("SYSTEM_SYNC")
                                    .build();
                            projectCategoryRepo.save(newCategory);
                            log.info("Successfully created new project category: {}", event.getProjectName());
                        }
                );
    }


    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleCompanyCreated(CompanyCreatedEvent event) {
        log.info("Received CompanyCreatedEvent, checking for company category sync for: '{}'", event.getCompanyName());

        // <<< SỬA LỖI: Sử dụng phương thức truy vấn chính xác đã có sẵn >>>
        companyCategoryRepo.findByCompanyNameIgnoreCaseAndIsDeletedFalse(event.getCompanyName())
                .ifPresentOrElse(
                        (existingCategory) -> {
                            log.info("Company category '{}' already exists. No action needed.", event.getCompanyName());
                        },
                        () -> {
                            log.info("Company category '{}' not found. Creating a new one...", event.getCompanyName());
                            CompanyCategoryEntity newCategory = CompanyCategoryEntity.builder()
                                    .companyName(event.getCompanyName())
                                    .isDeleted(false)
                                    .createdAt(LocalDateTime.now())
                                    .createdBy("SYSTEM_SYNC")
                                    .build();
                            companyCategoryRepo.save(newCategory);
                            log.info("Successfully created new company category: {}", event.getCompanyName());
                        }
                );
    }

    // --- Xử lý sự kiện CẬP NHẬT ---
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleProjectUpdated(ProjectUpdatedEvent event) {
        log.info("Received ProjectUpdatedEvent, syncing category from '{}' to '{}'", event.getOldName(), event.getNewName());
        if (event.getOldName().equalsIgnoreCase(event.getNewName())) {
            log.info("Project name has not changed. No category sync needed.");
            return;
        }

        projectCategoryRepo.findByProjectNameIgnoreCaseAndIsDeletedFalse(event.getOldName())
                .ifPresentOrElse(
                        (categoryToUpdate) -> {
                            categoryToUpdate.setProjectName(event.getNewName());
                            categoryToUpdate.setProjectType(event.getNewType());
                            categoryToUpdate.setConstructionLevel(event.getNewConstructionLevel());
                            categoryToUpdate.setUpdatedAt(LocalDateTime.now());
                            categoryToUpdate.setUpdatedBy("SYSTEM_SYNC");
                            projectCategoryRepo.save(categoryToUpdate);
                            log.info("Successfully updated project category from '{}' to '{}'", event.getOldName(), event.getNewName());
                        },
                        () -> log.warn("Could not find project category with old name '{}' to update.", event.getOldName())
                );
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleCompanyUpdated(CompanyUpdatedEvent event) {
        log.info("Received CompanyUpdatedEvent, syncing category from '{}' to '{}'", event.getOldName(), event.getNewName());
        if (event.getOldName().equalsIgnoreCase(event.getNewName())) {
            log.info("Company name has not changed. No category sync needed.");
            return;
        }

        // <<< SỬA LỖI: Sử dụng phương thức truy vấn chính xác >>>
        companyCategoryRepo.findByCompanyNameIgnoreCaseAndIsDeletedFalse(event.getOldName())
                .ifPresentOrElse(
                        (categoryToUpdate) -> {
                            categoryToUpdate.setCompanyName(event.getNewName());
                            categoryToUpdate.setUpdatedAt(LocalDateTime.now());
                            categoryToUpdate.setUpdatedBy("SYSTEM_SYNC");
                            companyCategoryRepo.save(categoryToUpdate);
                            log.info("Successfully updated company category from '{}' to '{}'", event.getOldName(), event.getNewName());
                        },
                        () -> log.warn("Could not find company category with old name '{}' to update.", event.getOldName())
                );
    }
}