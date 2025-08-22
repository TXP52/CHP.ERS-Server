# CHP-ERS: CHP Enterprise Resource Solution

## Overview

**CHP-ERS** (Employee Resource System) is a comprehensive, enterprise-grade web application designed to centralize and streamline Human Resources (HR) and project management operations. It provides a unified platform for managing employee profiles, tracking skills and certifications, overseeing project lifecycles, and automating complex approval workflows.

Built with **Java and the Spring Boot framework**, the system is engineered for scalability, security, and maintainability. It leverages a robust technology stack to deliver a seamless experience for employees, managers, and administrators.

---

## Key Business Flows & Modules

The application is structured around several core modules that work together to provide a holistic management solution.

### 1. Employee Profile Management

This module serves as the central hub for all employee information, enabling comprehensive tracking of personal and professional data.

* **Core Information**: Manages essential employee details, including contact information, personal data, and employment history through the `UserController` and `UserInfoEntity`.
* **Skills & Competencies**: Allows employees to list their professional skills (`UserSkillController`). This data can be validated and approved by managers, providing a clear view of the company's talent pool (`VerificationListener`).
* **Certifications & Qualifications**: A dedicated section for tracking academic degrees, professional certifications, and other qualifications (`CertificateController`). The system includes workflows for verification and reminders for expiring certificates (`CertificateExpiringEvent`).
* **Work & Project Experience**: Employees can document their professional work history (`WorkExperienceController`) and specific project involvement (`ProjectParticipationController`), creating a detailed and searchable resume within the system.

### 2. Organizational Structure Management

CHP-ERS provides tools to define and manage the company's organizational hierarchy.

* **Company & Department Management**: Administrators can create and manage different companies (`CompanyController`) and departments (`DepartmentController`) within the organization, assigning heads of departments and defining their structures.
* **User & Role Assignments**: Users can be assigned to specific departments and companies, ensuring that the system accurately reflects the organizational chart (`DepartmentServiceImpl`, `ContractServiceImpl`).

### 3. Project & Task Management

A powerful module for overseeing projects from inception to completion.

* **Project Creation & Management**: Project Managers can create new projects (`ProjectController`), assign team members with specific roles (e.g., Project Director, Team Lead), and track overall project progress.
* **Task Hierarchy**: The system supports a hierarchical task structure, allowing for complex projects to be broken down into parent tasks and sub-tasks (`TaskEntity` has a self-referencing `parent` field).
* **Task Assignment & Tracking**: Tasks can be assigned to individuals or teams, with clear roles such as Assignee, Approver, and Observer (`TaskController`, `UserTaskEnum`). Progress is tracked through a defined status system (e.g., Assigned, In Progress, Completed).

### 4. Dynamic Approval System

A flexible and powerful workflow engine designed to handle various approval processes throughout the application.

* **Configurable Workflows**: The system uses an annotation-based approach (`@RequiresApproval`) to flag actions that require approval, such as creating a new company or department.
* **Role-Based Approvers**: Approval requests are automatically routed to the appropriate individuals or roles based on predefined permissions (`ApprovalServiceImpl`).
* **Dead Letter Queue**: A built-in mechanism to capture and manage failed approval events (`DeadLetterQueueController`, `FailedApprovalEventEntity`), ensuring that no critical process is lost due to system errors. This allows administrators to review, retry, or manually resolve failed workflows.

### 5. Authorization & Security

A granular, Role-Based Access Control (RBAC) system secures the application and ensures that users can only access the information and functionalities relevant to their roles.

* **Resource-Based Permissions**: Access is controlled based on resources (e.g., `USER`, `PROJECT`, `TASK`) and operations (e.g., `CREATE`, `READ`, `UPDATE`, `DELETE`) defined in `ResourceEnum` and `OpEnum`.
* **Custom Annotations**: The system uses custom security annotations (e.g., `@ProjectPermissions.CanCreate`) to enforce permissions at the controller level, making the security rules clean and declarative.
* **Owner-Based Permissions**: In addition to RBAC, the system supports owner-based permissions (`OwnerPermissionChecker`), allowing users to edit their own profiles while restricting access for others.

### 6. Notification System

An event-driven notification system keeps users informed about important events and actions.

* **Multi-Channel Notifications**: Supports both in-app notifications and email alerts (`NotificationServiceImpl`).
* **Template-Driven**: Notification content is managed through templates (`NotificationTemplateEntity`, `base-layout.html`), allowing for easy customization and consistency.
* **Event-Based Triggers**: Notifications are triggered by various business events (`NotificationEventListener`), such as a new task assignment (`TaskAssignmentChangedEvent`), a request for approval (`ApprovalRequestCreatedEvent`), or an upcoming certificate expiration (`CertificateExpiringEvent`).

---

## Technical Architecture & Stack

CHP-ERS is built on a modern and robust technology stack, designed for performance and scalability.

* **Backend**:
    * **Framework**: Spring Boot
    * **Language**: Java 17
    * **Data Persistence**: Spring Data JPA with Hibernate
    * **Database**: PostgreSQL
    * **Security**: Spring Security for authentication and authorization (JWT-based)
    * **Caching**: Spring Cache with Redis for performance optimization
    * **Asynchronous Operations**: Spring's `@Async` for handling background tasks like file uploads and email notifications.

* **DevOps & Deployment**:
    * **Containerization**: Docker
    * **CI/CD**: GitHub Actions for automated building, testing, and deployment.
    * **Cloud Platform**: Deployed on Google Cloud Run for a scalable and serverless environment.

* **Key Integrations**:
    * **File Storage**: Google Drive for secure and scalable file storage (`GoogleDriveFileServiceImpl`).
    * **Email Service**: Gmail API for reliable email delivery (`GmailServiceImpl`).

This combination of technologies ensures that CHP-ERS is a reliable, secure, and high-performing platform for managing a company's most valuable resources: its people and projects.
