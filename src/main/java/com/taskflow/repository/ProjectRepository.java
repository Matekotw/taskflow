package com.taskflow.repository;

import com.taskflow.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Query("select p from ProjectMember m join m.project p where m.user.id = :userId order by p.createdAt desc")
    List<Project> findAllByMemberUserId(Long userId);
}
