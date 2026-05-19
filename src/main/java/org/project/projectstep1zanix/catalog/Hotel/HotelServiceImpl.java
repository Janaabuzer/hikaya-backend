package org.project.projectstep1zanix.catalog.Hotel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

import org.project.projectstep1zanix.Users.AppUser;
import org.project.projectstep1zanix.Users.AppUserRepository;
import org.project.projectstep1zanix.Users.Manager;
import org.project.projectstep1zanix.Users.ManagerRepository;
import org.project.projectstep1zanix.Users.Role;
import org.project.projectstep1zanix.catalog.RoomType.RoomTypeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class HotelServiceImpl implements HotelService {
    private final HotelRepository hotelRepository;
    private final AppUserRepository appUserRepository;
    private final ManagerRepository managerRepository;
    private final RoomTypeRepository roomTypeRepository;

    public HotelServiceImpl(
            HotelRepository hotelRepository,
            AppUserRepository appUserRepository,
            ManagerRepository managerRepository,
            RoomTypeRepository roomTypeRepository
    ) {
        this.hotelRepository = hotelRepository;
        this.appUserRepository = appUserRepository;
        this.managerRepository = managerRepository;
        this.roomTypeRepository = roomTypeRepository;
    }

    @Override
    public Hotel createHotel(Hotel hotel) {
        return createHotel(hotel, null);
    }

    @Override
    public Hotel createHotel(Hotel hotel, Long managerId) {
        AppUser user = currentUser();

        if (user.getRoles().contains(Role.ADMIN)) {
            hotel.setManager(resolveManager(managerId));
            return hotelRepository.save(hotel);
        }

        if (user.getRoles().contains(Role.MANAGER)) {
            hotel.setManager(ensureManagerProfile(user));
            return hotelRepository.save(hotel);
        }

        throw new AccessDeniedException("Only ADMIN or MANAGER can create hotels");
    }

    @Override
    public Hotel getHotelById(Long id) {
        return hotelRepository.findById(id)
                .orElseThrow(() -> new HotelNotFoundException("Hotel not found with ID: " + id));
    }

    @Override
    public HotelPagedResponse<Hotel> findAll(String country, String city, Double minRating,
                                              Double maxPrice, List<String> amenities,
                                              Pageable pageable) {
        Specification<Hotel> spec = Specification.where(HotelSpecifications.hasCountry(country))
                .and(HotelSpecifications.hasCity(city))
                .and(HotelSpecifications.hasMinRating(minRating))
                .and(HotelSpecifications.hasMaxRoomPrice(maxPrice))
                .and(HotelSpecifications.hasAmenities(amenities));

        Page<Hotel> hotelsPage = hotelRepository.findAll(spec, pageable);

        return convertPageToPagedResponse(hotelsPage);
    }

    @Override
    public HotelPagedResponse<Hotel> findManagedHotels(Pageable pageable) {
        AppUser user = currentUser();

        if (user.getRoles().contains(Role.ADMIN)) {
            return findAll(null, null, null, null, null, pageable);
        }

        if (!user.getRoles().contains(Role.MANAGER)) {
            throw new AccessDeniedException("Only ADMIN or MANAGER can view managed hotels");
        }

        Manager manager = ensureManagerProfile(user);
        return convertPageToPagedResponse(hotelRepository.findByManager_Id(manager.getId(), pageable));
    }

    @Override
    public HotelSearchOptionsResponse getSearchOptions() {
        List<String> cities = mergeCaseInsensitive(
                hotelRepository.findDistinctCities(),
                List.of()
        );
        List<String> countries = mergeCaseInsensitive(
                hotelRepository.findDistinctCountries(),
                List.of()
        );
        List<String> amenities = mergeCaseInsensitive(
                hotelRepository.findDistinctAmenities(),
                roomTypeRepository.findDistinctAmenities()
        );

        return new HotelSearchOptionsResponse(
                cities,
                countries,
                hotelRepository.findDistinctRatings(),
                amenities,
                roomTypeRepository.findDistinctCapacities()
        );
    }

    @Override
    public List<HotelManagerOptionDto> getManagerOptions() {
        return appUserRepository.findByRole(Role.MANAGER)
                .stream()
                .map(this::ensureManagerProfile)
                .map(this::toManagerOption)
                .toList();
    }

    @Override
    public Hotel updateHotel(Long id, Hotel hotel) {
        return updateHotelDetails(id, hotel, null, false);
    }

    @Override
    public Hotel updateHotel(Long id, Hotel hotel, Long managerId) {
        AppUser user = currentUser();
        return updateHotelDetails(id, hotel, managerId, user.getRoles().contains(Role.ADMIN));
    }

    private Hotel updateHotelDetails(Long id, Hotel hotel, Long managerId, boolean canAssignManager) {
        Hotel existingHotel = getHotelById(id);
        existingHotel.setName(hotel.getName());
        existingHotel.setCity(hotel.getCity());
        existingHotel.setCountry(hotel.getCountry());
        existingHotel.setDescription(hotel.getDescription());
        existingHotel.setRating(hotel.getRating());
        existingHotel.setAddress(hotel.getAddress());
        existingHotel.setLatitude(hotel.getLatitude());
        existingHotel.setLongitude(hotel.getLongitude());
        existingHotel.setAmenities(hotel.getAmenities());
        if (canAssignManager) {
            existingHotel.setManager(resolveManager(managerId));
        }
        return hotelRepository.save(existingHotel);
    }

    @Override
    public void deleteHotel(Long id) {
        Hotel hotel = getHotelById(id);
        hotelRepository.delete(hotel);
    }

    private HotelPagedResponse<Hotel> convertPageToPagedResponse(Page<Hotel> hotelsPage) {
        HotelPagedResponse<Hotel> pagedResponse = new HotelPagedResponse<>();
        pagedResponse.setContent(hotelsPage.getContent());
        pagedResponse.setPage(hotelsPage.getNumber());
        pagedResponse.setSize(hotelsPage.getSize());
        pagedResponse.setTotalElements(hotelsPage.getTotalElements());
        pagedResponse.setTotalPages(hotelsPage.getTotalPages());
        return pagedResponse;
    }

    private List<String> mergeCaseInsensitive(List<String> first, List<String> second) {
        TreeMap<String, String> values = new TreeMap<>(Comparator.naturalOrder());

        List<String> combined = new ArrayList<>();
        if (first != null) {
            combined.addAll(first);
        }
        if (second != null) {
            combined.addAll(second);
        }

        combined.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .forEach(value -> values.putIfAbsent(value.toLowerCase(Locale.ROOT), value));

        return new ArrayList<>(values.values());
    }

    private Authentication currentAuthentication() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || auth.getName() == null || "anonymousUser".equals(auth.getName())) {
            throw new AccessDeniedException("Authentication is required");
        }

        return auth;
    }

    private AppUser currentUser() {
        Authentication auth = currentAuthentication();

        if (auth.getPrincipal() instanceof Jwt jwt) {
            Number userId = jwt.getClaim("userId");

            if (userId != null) {
                return appUserRepository.findById(userId.longValue())
                        .orElseThrow(() -> new AccessDeniedException("Authenticated user not found"));
            }
        }

        String login = auth.getName();

        return appUserRepository.findByEmail(login)
                .or(() -> appUserRepository.findByUsername(login))
                .orElseThrow(() -> new AccessDeniedException("Authenticated user not found"));
    }

    private Manager ensureManagerProfile(AppUser user) {
        return managerRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Manager manager = new Manager();
                    manager.setFullName(displayName(user));
                    manager.setUser(user);
                    return managerRepository.save(manager);
                });
    }

    private Manager resolveManager(Long managerId) {
        if (managerId == null) {
            return null;
        }

        return managerRepository.findById(managerId)
                .orElseThrow(() -> new IllegalArgumentException("Manager not found with ID: " + managerId));
    }

    private HotelManagerOptionDto toManagerOption(Manager manager) {
        AppUser user = manager.getUser();
        return new HotelManagerOptionDto(
                manager.getId(),
                user != null ? user.getId() : null,
                user != null ? user.getUsername() : null,
                user != null ? user.getEmail() : null,
                manager.getFullName()
        );
    }

    private String displayName(AppUser user) {
        if (user.getUsername() != null && !user.getUsername().isBlank()) {
            return user.getUsername();
        }

        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            return user.getEmail();
        }

        return "Manager";
    }
}
