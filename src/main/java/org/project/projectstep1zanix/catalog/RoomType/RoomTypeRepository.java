package org.project.projectstep1zanix.catalog.RoomType;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface RoomTypeRepository extends JpaRepository<RoomType, Long>, JpaSpecificationExecutor<RoomType> {
    List<RoomType> findByHotelId(Long hotelId);
    Optional<RoomType> findByIdAndHotelId(Long id, Long hotelId);

    @Query("select distinct amenity from RoomType rt join rt.amenities amenity where amenity is not null and amenity <> '' order by amenity")
    List<String> findDistinctAmenities();

    @Query("select distinct rt.capacity from RoomType rt where rt.capacity is not null order by rt.capacity")
    List<Integer> findDistinctCapacities();
}
