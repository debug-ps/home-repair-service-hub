package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class RepairRequestService {

    private final RepairRequestRepository listingRepo;
    private final CustomerProfileRepository profileRepo;

    public RepairRequestService(RepairRequestRepository listingRepo,
                                CustomerProfileRepository profileRepo) {
        this.listingRepo = listingRepo;
        this.profileRepo = profileRepo;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        CustomerProfile owner = loadOwner(request.customerId());
        RepairRequest saved = listingRepo.saveAndFlush(new RepairRequest(
                request.title().trim(),
                request.description().trim(),
                CustomerProfileService.normalizeTags(request.tags()),
                owner
        ));
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findAll() {
        return listingRepo.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(Long id) {
        return mapToResponse(loadListing(id));
    }

    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest current = loadListing(id);
        CustomerProfile owner = loadOwner(request.customerId());

        current.setTitle(request.title().trim());
        current.setDescription(request.description().trim());
        current.setTags(CustomerProfileService.normalizeTags(request.tags()));
        current.setOwner(owner);

        return mapToResponse(listingRepo.saveAndFlush(current));
    }

    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest current = loadListing(id);

        if (request.title() != null) {
            String trimmed = request.title().trim();
            if (trimmed.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title must not be blank");
            }
            current.setTitle(trimmed);
        }
        if (request.description() != null) {
            String trimmed = request.description().trim();
            if (trimmed.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must not be blank");
            }
            current.setDescription(trimmed);
        }
        if (request.tags() != null) {
            current.setTags(CustomerProfileService.normalizeTags(request.tags()));
        }
        if (request.customerId() != null) {
            current.setOwner(loadOwner(request.customerId()));
        }

        return mapToResponse(listingRepo.saveAndFlush(current));
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag parameter must not be blank");
        }
        return listingRepo.findDistinctByTag(tag.trim()).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID must be positive");
        }
        if (!profileRepo.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "CustomerProfile not found: " + ownerId);
        }
        return listingRepo.findByOwner_Id(ownerId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    private RepairRequest loadListing(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Listing ID must be positive");
        }
        return listingRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "RepairRequest not found: " + id));
    }

    private CustomerProfile loadOwner(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer ID must be positive");
        }
        return profileRepo.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "CustomerProfile not found: " + customerId));
    }

    private RepairRequestResponse mapToResponse(RepairRequest entity) {
        return new RepairRequestResponse(
                entity.getId(),
                entity.getTitle(),
                entity.getDescription(),
                List.copyOf(entity.getTags()),
                entity.getOwner().getId()
        );
    }
}
