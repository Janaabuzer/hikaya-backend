package org.project.projectstep1zanix.catalog.Hotel;

import org.project.projectstep1zanix.file.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class HotelImageServiceImpl implements HotelImageService {

    private static final Logger log = LoggerFactory.getLogger(HotelImageServiceImpl.class);

    private final HotelRepository hotelRepository;
    private final FileStorageService fileStorageService;
    private final HotelMapper hotelMapper;

    public HotelImageServiceImpl(
            HotelRepository hotelRepository,
            FileStorageService fileStorageService,
            HotelMapper hotelMapper) {
        this.hotelRepository = hotelRepository;
        this.fileStorageService = fileStorageService;
        this.hotelMapper = hotelMapper;
    }

    // ─── Upload ──────────────────────────────────────────────────────────────

    @Override
    public HotelResponseDto uploadImage(Long hotelId, MultipartFile file) {
        log.info("Starting hotel image upload hotelId={} originalFilename={} sizeBytes={}",
                hotelId, file.getOriginalFilename(), file.getSize());
        Hotel hotel = findHotelOrThrow(hotelId);

        if (hotel.getImageUrl() != null && !hotel.getImageUrl().isEmpty()) {
            log.warn("Hotel image upload rejected hotelId={} reason=existing_image currentImageUrl={}",
                    hotelId, hotel.getImageUrl());
            throw new IllegalStateException(
                    "Hotel already has an image. Use the PUT endpoint to replace it.");
        }

        String imageUrl = fileStorageService.saveFile(file, "hotels");
        hotel.setImageUrl(imageUrl);
        hotelRepository.save(hotel);
        log.info("Hotel image upload saved hotelId={} imageUrl={}", hotelId, imageUrl);

        return hotelMapper.toResponseDto(hotel);
    }

    // ─── Update ──────────────────────────────────────────────────────────────

    @Override
    public HotelResponseDto updateImage(Long hotelId, MultipartFile file) {
        log.info("Starting hotel image replace hotelId={} originalFilename={} sizeBytes={}",
                hotelId, file.getOriginalFilename(), file.getSize());
        Hotel hotel = findHotelOrThrow(hotelId);

        // Delete the old image file if one exists
        String oldImageUrl = hotel.getImageUrl();
        if (oldImageUrl != null && !oldImageUrl.isEmpty()) {
            log.info("Deleting previous hotel image hotelId={} oldImageUrl={}", hotelId, oldImageUrl);
            fileStorageService.deleteFile(oldImageUrl);
        }

        String newImageUrl = fileStorageService.saveFile(file, "hotels");
        hotel.setImageUrl(newImageUrl);
        hotelRepository.save(hotel);
        log.info("Hotel image replace saved hotelId={} imageUrl={}", hotelId, newImageUrl);

        return hotelMapper.toResponseDto(hotel);
    }

    // ─── Delete ──────────────────────────────────────────────────────────────

    @Override
    public void deleteImage(Long hotelId) {
        log.info("Starting hotel image delete hotelId={}", hotelId);
        Hotel hotel = findHotelOrThrow(hotelId);

        String imageUrl = hotel.getImageUrl();
        if (imageUrl == null || imageUrl.isEmpty()) {
            log.warn("Hotel image delete rejected hotelId={} reason=no_image", hotelId);
            throw new IllegalStateException("Hotel with ID " + hotelId + " has no image to delete.");
        }

        fileStorageService.deleteFile(imageUrl);
        hotel.setImageUrl(null);
        hotelRepository.save(hotel);
        log.info("Hotel image delete saved hotelId={} deletedImageUrl={}", hotelId, imageUrl);
    }

    // ─── Get URL ─────────────────────────────────────────────────────────────

    @Override
    public String getImageUrl(Long hotelId) {
        Hotel hotel = findHotelOrThrow(hotelId);

        if (hotel.getImageUrl() == null || hotel.getImageUrl().isEmpty()) {
            throw new HotelNotFoundException("No image found for hotel with ID: " + hotelId);
        }

        return hotel.getImageUrl();
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Hotel findHotelOrThrow(Long hotelId) {
        return hotelRepository.findById(hotelId)
                .orElseThrow(() -> new HotelNotFoundException("Hotel not found with ID: " + hotelId));
    }
}
