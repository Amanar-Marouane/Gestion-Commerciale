package com.facturationservice.demo.repository;

import com.facturationservice.demo.entity.Bill;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BillRepository extends JpaRepository<Bill, Long> {

    @EntityGraph(attributePaths = "items")
    @Query("select b from Bill b where b.id = :id")
    Optional<Bill> findByIdWithItems(@Param("id") Long id);

    @EntityGraph(attributePaths = "items")
    @Query("select distinct b from Bill b")
    List<Bill> findAllWithItems();
}
