package org.project.projectstep1zanix.catalog.Hotel;

import java.util.List;

public record HotelSearchOptionsResponse(
        List<String> cities,
        List<String> countries,
        List<Double> ratings,
        List<String> amenities,
        List<Integer> guestCounts
) {
}
