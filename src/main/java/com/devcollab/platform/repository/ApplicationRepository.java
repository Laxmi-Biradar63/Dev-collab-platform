// package com.devcollab.platform.repository;

// import com.devcollab.platform.entity.Application;
// import org.springframework.data.jpa.repository.JpaRepository;
// import org.springframework.stereotype.Repository;

// import java.util.List;

// @Repository
// public interface ProjectApplicationRepository extends JpaRepository<Application, Long> {
//     List<Application> findByProjectId(Long projectId);
//     List<Application> findByApplicantId(Long applicantId);
// }
package com.devcollab.platform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.devcollab.platform.entity.Application;
import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByProjectId(Long projectId);

    List<Application> findByUserId(Long userId);
}