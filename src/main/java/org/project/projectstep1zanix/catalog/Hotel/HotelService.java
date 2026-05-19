package org.project.projectstep1zanix.catalog.Hotel;

import java.util.List;

import org.springframework.data.domain.Pageable;

public interface HotelService {

    Hotel createHotel(Hotel hotel);

    Hotel createHotel(Hotel hotel, Long managerId);

    Hotel getHotelById(Long id);

    HotelPagedResponse<Hotel> findAll(String country, String city, Double minRating,
                                      Double maxPrice, List<String> amenities, Pageable pageable);

    HotelPagedResponse<Hotel> findManagedHotels(Pageable pageable);

    HotelSearchOptionsResponse getSearchOptions();

    List<HotelManagerOptionDto> getManagerOptions();

    Hotel updateHotel(Long id, Hotel hotel);

    Hotel updateHotel(Long id, Hotel hotel, Long managerId);

    void deleteHotel(Long id);
}
