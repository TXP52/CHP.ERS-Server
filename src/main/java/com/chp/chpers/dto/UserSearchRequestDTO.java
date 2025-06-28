package com.chp.chpers.dto;

import java.util.List;

public class UserSearchRequestDTO {
    public record UserSearchRequest(
            // Các trường lọc bằng text (vì không có ID)
            String universityMajor,
            String certificateMajor,
            String certificateRank,
            String projectRole,
            String projectType,
            Integer constructionLevel,

            // Các trường lọc bằng ID
            Boolean certificateIsActive,
            List<Integer> tagIds,
            Integer minYearsOfExperience,
            Integer maxYearsOfExperience,
            List<Integer> companyIds,
            List<Integer> skillIds,

            // --- THAY ĐỔI: Chuyển sang kiểu đối tượng để có thể nhận giá trị null ---
            Integer page,
            Integer size,
            String sortBy,
            String sortDir
    ) {
        // --- THÊM: Ghi đè các phương thức truy cập để cung cấp giá trị mặc định ---

        /**
         * Trả về trang yêu cầu, hoặc trang 0 (trang đầu tiên) nếu không được cung cấp.
         */
        @Override
        public Integer page() {
            return (page == null || page < 0) ? 0 : page;
        }

        /**
         * Trả về kích thước trang, hoặc 10 nếu không được cung cấp.
         */
        @Override
        public Integer size() {
            return (size == null || size <= 0) ? 10 : size;
        }

        /**
         * Trả về trường để sắp xếp, hoặc "username" nếu không được cung cấp.
         */
        @Override
        public String sortBy() {
            return (sortBy == null || sortBy.isBlank()) ? "id" : sortBy;
        }

        /**
         * Trả về hướng sắp xếp, hoặc "asc" (tăng dần) nếu không được cung cấp.
         */
        @Override
        public String sortDir() {
            return (sortDir == null || sortDir.isBlank()) ? "asc" : sortDir;
        }
    }
}