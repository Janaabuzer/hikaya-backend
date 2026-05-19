package org.project.projectstep1zanix.catalog.Hotel;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository

public interface HotelRepository extends JpaRepository<Hotel, Long>, JpaSpecificationExecutor<Hotel> {

    Page<Hotel> findByManager_Id(Long managerId, Pageable pageable);

    @Modifying
    @Query("update Hotel h set h.manager = null where h.manager.id = :managerId")
    int clearManager(@Param("managerId") Long managerId);

    @Query("select distinct h.city from Hotel h where h.city is not null and h.city <> '' order by h.city")
    List<String> findDistinctCities();

    @Query("select distinct h.country from Hotel h where h.country is not null and h.country <> '' order by h.country")
    List<String> findDistinctCountries();

    @Query("select distinct h.rating from Hotel h where h.rating is not null order by h.rating")
    List<Double> findDistinctRatings();

    @Query("select distinct amenity from Hotel h join h.amenities amenity where amenity is not null and amenity <> '' order by amenity")
    List<String> findDistinctAmenities();

}
