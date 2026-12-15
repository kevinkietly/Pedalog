package com.pedalog.api.bike;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BikeRepository extends JpaRepository<Bike, Long> {

    List<Bike> findAllByOrderByNameAsc();
}
