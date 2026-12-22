package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.service.RepairRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/listings")
public class RepairRequestController {

    private final RepairRequestService listingService;

    public RepairRequestController(RepairRequestService listingService) {
        this.listingService = listingService;
    }

    @PostMapping
    public ResponseEntity<RepairRequestResponse> create(
            @Valid @RequestBody RepairRequestCreateRequest payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(listingService.create(payload));
    }

    @GetMapping
    public ResponseEntity<List<RepairRequestResponse>> findAll() {
        return ResponseEntity.ok(listingService.findAll());
    }

    @GetMapping("/search")
    public ResponseEntity<List<RepairRequestResponse>> searchByTag(@RequestParam("tag") String tag) {
        return ResponseEntity.ok(listingService.searchByTag(tag));
    }

    @GetMapping("/by-owner/{ownerId}")
    public ResponseEntity<List<RepairRequestResponse>> findByOwnerId(@PathVariable("ownerId") Long ownerId) {
        return ResponseEntity.ok(listingService.findByOwnerId(ownerId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RepairRequestResponse> findById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(listingService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RepairRequestResponse> replace(
            @PathVariable("id") Long id,
            @Valid @RequestBody RepairRequestReplaceRequest payload) {
        return ResponseEntity.ok(listingService.replace(id, payload));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<RepairRequestResponse> patch(
            @PathVariable("id") Long id,
            @Valid @RequestBody RepairRequestPatchRequest payload) {
        return ResponseEntity.ok(listingService.patch(id, payload));
    }
}
