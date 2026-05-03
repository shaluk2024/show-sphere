package com.showsphere.controller;

import com.showsphere.model.dto.CreateShowRequest;
import com.showsphere.model.dto.ShowDTO;
import com.showsphere.service.ShowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")   // Class-level: all methods require ADMIN
class AdminController {

    private final ShowService showService;

    /** Create a new show */
    @PostMapping("/shows")
    public ResponseEntity<ShowDTO> createShow(@Valid @RequestBody CreateShowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(showService.createShow(request));
    }

    /** Update show details */
    @PutMapping("/shows/{showId}")
    public ResponseEntity<ShowDTO> updateShow(
            @PathVariable Long showId,
            @Valid @RequestBody CreateShowRequest request) {
        return ResponseEntity.ok(showService.updateShow(showId, request));
    }

    /** Deactivate a show (soft delete) */
    @DeleteMapping("/shows/{showId}")
    public ResponseEntity<Void> deactivateShow(@PathVariable Long showId) {
        showService.deactivateShow(showId);
        return ResponseEntity.noContent().build();
    }
}
