package com.showsphere.service;

import com.showsphere.exception.ShowNotFoundException;
import com.showsphere.exception.VenueNotFoundException;
import com.showsphere.model.dto.*;
import com.showsphere.entity.*;
import com.showsphere.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * ShowService
 *
 * Handles:
 * - CRUD for shows (admin)
 * - Browsing shows (public/user) with Redis caching
 * - Seat availability (combines Redis lock state + DB booking state)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ShowService {

    private final ShowRepository showRepository;
    private final VenueRepository venueRepository;
    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;
    private final SeatLockService seatLockService;
    private final RedisTemplate<String, Object> redisTemplate;

    @Value("${showsphere.redis.show-cache-ttl-seconds:600}")
    private long showCacheTtl;

    private static final String SHOW_CACHE_PREFIX = "show:cache:";

    // ==========================================
    // Admin: Create Show
    // ==========================================

    @Transactional
    public ShowDTO createShow(CreateShowRequest request) {
        Venue venue = venueRepository.findById(request.getVenueId())
                .orElseThrow(() -> new VenueNotFoundException(request.getVenueId()));

        Show show = Show.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .genre(request.getGenre())
                .language(request.getLanguage())
                .showTime(request.getShowTime())
                .durationMinutes(request.getDurationMinutes())
                .basePrice(request.getBasePrice())
                .venue(venue)
                .posterUrl(request.getPosterUrl())
                .active(true)
                .build();

        show = showRepository.save(show);
        log.info("Show created: {} at venue: {}", show.getTitle(), venue.getName());

        // Invalidate show list cache
        redisTemplate.delete(SHOW_CACHE_PREFIX + "all");

        return mapToDTO(show);
    }

    // ==========================================
    // Admin: Update Show
    // ==========================================

    @Transactional
    public ShowDTO updateShow(Long showId, CreateShowRequest request) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ShowNotFoundException(showId));

        show.setTitle(request.getTitle());
        show.setDescription(request.getDescription());
        show.setGenre(request.getGenre());
        show.setLanguage(request.getLanguage());
        show.setShowTime(request.getShowTime());
        show.setDurationMinutes(request.getDurationMinutes());
        show.setBasePrice(request.getBasePrice());
        show.setPosterUrl(request.getPosterUrl());

        show = showRepository.save(show);

        // Bust cache for this show
        redisTemplate.delete(SHOW_CACHE_PREFIX + showId);
        redisTemplate.delete(SHOW_CACHE_PREFIX + "all");

        return mapToDTO(show);
    }

    // ==========================================
    // Public: Get All Active Shows (cached)
    // ==========================================

    @SuppressWarnings("unchecked")
    public List<ShowDTO> getAllActiveShows() {
        String cacheKey = SHOW_CACHE_PREFIX + "all";

        // Check Redis cache first
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("Cache HIT for all shows");
            return (List<ShowDTO>) cached;
        }

        // Cache MISS - query DB
        log.debug("Cache MISS for all shows - querying DB");
        List<Show> shows = showRepository.findByActiveTrueOrderByShowTimeAsc();
        List<ShowDTO> dtos = shows.stream().map(this::mapToDTO).toList();

        // Store in Redis
        redisTemplate.opsForValue().set(cacheKey, dtos, showCacheTtl, TimeUnit.SECONDS);

        return dtos;
    }

    // ==========================================
    // Public: Get Show by ID (cached)
    // ==========================================

    public ShowDTO getShowById(Long showId) {
        String cacheKey = SHOW_CACHE_PREFIX + showId;

        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return (ShowDTO) cached;
        }

        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ShowNotFoundException(showId));

        ShowDTO dto = mapToDTO(show);
        redisTemplate.opsForValue().set(cacheKey, dto, showCacheTtl, TimeUnit.SECONDS);
        return dto;
    }

    // ==========================================
    // Seat Availability
    // ==========================================

    public List<SeatAvailabilityDTO> getSeatAvailability(Long showId) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ShowNotFoundException(showId));

        List<Seat> allSeats = seatRepository.findByVenueId(show.getVenue().getId());

        // Seats already DB-booked (CONFIRMED bookings)
        List<Long> confirmedSeatIds = bookingRepository.findConfirmedSeatIdsForShow(showId);

        return allSeats.stream().map(seat -> {
            boolean dbBooked = confirmedSeatIds.contains(seat.getId());
            boolean redisLocked = seatLockService.isSeatLocked(showId, seat.getId());

            return SeatAvailabilityDTO.builder()
                    .seatId(seat.getId())
                    .rowLabel(seat.getRowLabel())
                    .seatNumber(seat.getSeatNumber())
                    .category(seat.getCategory())
                    .price(show.getBasePrice().multiply(seat.getPriceMultiplier()))
                    .available(!dbBooked && !redisLocked)
                    .locked(redisLocked)
                    .build();
        }).toList();
    }

    // ==========================================
    // Admin: Deactivate Show
    // ==========================================

    @Transactional
    public void deactivateShow(Long showId) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ShowNotFoundException(showId));
        show.setActive(false);
        showRepository.save(show);
        redisTemplate.delete(SHOW_CACHE_PREFIX + showId);
        redisTemplate.delete(SHOW_CACHE_PREFIX + "all");
        log.info("Show deactivated: {}", showId);
    }

    // ---- Mapper ----

    private ShowDTO mapToDTO(Show show) {
        return ShowDTO.builder()
                .id(show.getId())
                .title(show.getTitle())
                .description(show.getDescription())
                .genre(show.getGenre())
                .language(show.getLanguage())
                .showTime(show.getShowTime())
                .durationMinutes(show.getDurationMinutes())
                .basePrice(show.getBasePrice())
                .venueName(show.getVenue().getName())
                .venueCity(show.getVenue().getCity())
                .posterUrl(show.getPosterUrl())
                .active(show.getActive())
                .build();
    }
}