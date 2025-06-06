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
            List<Integer> companyIds,
            List<Integer> skillIds,

            // Phân trang
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {}
}