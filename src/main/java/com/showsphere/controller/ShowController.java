package com.showsphere.controller;

import com.showsphere.model.dto.SeatAvailabilityDTO;
import com.showsphere.model.dto.ShowDTO;
import com.showsphere.service.ShowService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
class ShowController {

    private final ShowService showService;

    /** Public - anyone can browse shows */
    @GetMapping("/public/shows")
    public ResponseEntity<List<ShowDTO>> getAllShows() {
        List<ShowDTO> shows = List.of(
                new ShowDTO(1L, "Avengers: Endgame",
                        "After the devastating events of Infinity War, the Avengers assemble once more.",
                        "Action", "English",
                        LocalDateTime.of(2026, 5, 5, 18, 30),
                        181,
                        new BigDecimal("350.00"),
                        "PVR Cinemas", "Delhi",
                        "https://example.com/posters/avengers-endgame.jpg",
                        true),

                new ShowDTO(2L, "RRR",
                        "A fictional story about two revolutionaries.",
                        "Action/Drama", "Telugu",
                        LocalDateTime.of(2026, 5, 5, 20, 0),
                        182,
                        new BigDecimal("250.00"),
                        "INOX Nehru Place", "Delhi",
                        "https://example.com/posters/rrr.jpg",
                        true)
        );

        return ResponseEntity.ok(shows);
        //return ResponseEntity.ok(showService.getAllActiveShows());
    }

    /** Public - show detail */
    @GetMapping("/public/shows/{showId}")
    public ResponseEntity<ShowDTO> getShow(@PathVariable Long showId) {
        return ResponseEntity.ok(showService.getShowById(showId));
    }

    /** Auth - seat availability (needs login to see locking state) */
    @GetMapping("/shows/{showId}/seats")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<SeatAvailabilityDTO>> getSeatAvailability(@PathVariable Long showId) {
        return ResponseEntity.ok(showService.getSeatAvailability(showId));
    }
}
