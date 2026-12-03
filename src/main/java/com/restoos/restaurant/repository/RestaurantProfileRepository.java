package com.restoos.restaurant.repository;

import com.restoos.restaurant.domain.RestaurantProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RestaurantProfileRepository extends JpaRepository<RestaurantProfile, Long> {

    Optional<RestaurantProfile> findBySingletonKey(short singletonKey);
}

